import { defineConfig, type Plugin } from 'vite';
import react from '@vitejs/plugin-react-swc';
import tailwindcss from '@tailwindcss/vite';
import path from 'path';
import fs from 'fs';
import https from 'https';

function createTileMiddleware() {
  const cacheDir = path.resolve(__dirname, '.cache/tiles');
  const offlineDir = path.resolve(__dirname, '../hanoi-map-tiles');
  if (!fs.existsSync(cacheDir)) {
    fs.mkdirSync(cacheDir, { recursive: true });
  }

  return (req: { url?: string }, res: any, next: () => void) => {
    const url = req.url || '';

    const iconMatch = url.match(/^\/tiles\/leaflet\/(marker-icon(?:-2x)?\.png|marker-shadow\.png)/);
    if (iconMatch) {
      const iconPath = path.join(offlineDir, 'leaflet', iconMatch[1]);
      if (fs.existsSync(iconPath)) {
        res.setHeader('Content-Type', 'image/png');
        res.setHeader('Cache-Control', 'public, max-age=2592000, immutable');
        return fs.createReadStream(iconPath).pipe(res);
      }
    }

    const match = url.match(/^\/tiles\/(hot\/)?(\d+)\/(\d+)\/(\d+)\.png/);
    if (!match) return next();

    const [, , z, x, y] = match;
    const offlinePath = path.join(offlineDir, z, x, `${y}.png`);
    if (fs.existsSync(offlinePath)) {
      res.setHeader('Content-Type', 'image/png');
      res.setHeader('Cache-Control', 'public, max-age=31536000, immutable');
      res.setHeader('X-Tile-Cache', 'OFFLINE-HIT');
      return fs.createReadStream(offlinePath).pipe(res);
    }

    const tileFilePath = path.join(cacheDir, `${z}_${x}_${y}.png`);
    if (fs.existsSync(tileFilePath)) {
      res.setHeader('Content-Type', 'image/png');
      res.setHeader('Cache-Control', 'public, max-age=31536000, immutable');
      res.setHeader('X-Tile-Cache', 'HIT');
      return fs.createReadStream(tileFilePath).pipe(res);
    }

    const upstreamUrl = `https://a.tile.openstreetmap.fr/hot/${z}/${x}/${y}.png`;
    https.get(upstreamUrl, { headers: { 'User-Agent': 'RoomiDevServer/1.0' } }, (upstreamRes) => {
      if (upstreamRes.statusCode === 200) {
        res.setHeader('Content-Type', 'image/png');
        res.setHeader('Cache-Control', 'public, max-age=31536000, immutable');
        res.setHeader('X-Tile-Cache', 'MISS');
        const fileStream = fs.createWriteStream(tileFilePath);
        upstreamRes.pipe(fileStream);
        upstreamRes.pipe(res);
      } else {
        res.statusCode = upstreamRes.statusCode || 404;
        res.end();
      }
    }).on('error', (err) => {
      console.error('[TileServer Error]:', err.message);
      res.statusCode = 502;
      res.end('Tile fetch error');
    });
  };
}

function tileServerPlugin(): Plugin {
  const middleware = createTileMiddleware();
  return {
    name: 'vite-tile-server',
    configureServer(server) {
      server.middlewares.use(middleware);
    },
    configurePreviewServer(server) {
      server.middlewares.use(middleware);
    },
  };
}

// https://vite.dev/config/
export default defineConfig({
  root: path.resolve(__dirname),
  plugins: [react(), tailwindcss(), tileServerPlugin()],
  resolve: {
    alias: {
      '@': path.resolve(__dirname, './src'),
    },
  },
  server: {
    port: 5173,
    open: true,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/uploads': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/ws': {
        target: 'http://localhost:8080',
        ws: true,
        changeOrigin: true,
      },
    },
  },
});

