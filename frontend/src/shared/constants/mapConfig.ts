import L from 'leaflet';

export const MAP_TILE_URL = import.meta.env.VITE_MAP_TILE_URL || '/tiles/{z}/{x}/{y}.png';

let defaultIconsConfigured = false;

export function ensureLeafletDefaultIcons(): void {
  if (defaultIconsConfigured) return;
  defaultIconsConfigured = true;
  delete (L.Icon.Default.prototype as unknown as { _getIconUrl?: unknown })._getIconUrl;
  L.Icon.Default.mergeOptions({
    iconRetinaUrl: '/tiles/leaflet/marker-icon-2x.png',
    iconUrl: '/tiles/leaflet/marker-icon.png',
    shadowUrl: '/tiles/leaflet/marker-shadow.png',
  });
}
