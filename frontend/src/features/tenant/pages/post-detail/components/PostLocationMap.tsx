import React, { useEffect, useRef } from 'react';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import { MapPin, ExternalLink, Navigation } from 'lucide-react';

// Custom Pin Marker cho Leaflet đồng bộ toàn sàn Roomi
const pinIcon = L.divIcon({
  className: 'custom-location-pin',
  html: `
    <div style="
      display: flex;
      align-items: center;
      justify-content: center;
      width: 36px;
      height: 36px;
      background: #EF4444;
      color: white;
      border-radius: 50% 50% 50% 0;
      transform: rotate(-45deg);
      border: 3px solid white;
      box-shadow: 0 4px 10px rgba(0,0,0,0.35);
    ">
      <div style="
        width: 10px;
        height: 10px;
        background: white;
        border-radius: 50%;
        transform: rotate(45deg);
      "></div>
    </div>
  `,
  iconSize: [36, 36],
  iconAnchor: [18, 36],
  popupAnchor: [0, -36],
});

interface PostLocationMapProps {
  latitude?: number;
  longitude?: number;
  address?: string;
  roomName?: string;
  embedded?: boolean;
  headless?: boolean;
}

export const PostLocationMap: React.FC<PostLocationMapProps> = ({
  latitude,
  longitude,
  address,
  roomName,
  embedded = false,
  headless = false,
}) => {
  const mapContainerRef = useRef<HTMLDivElement>(null);
  const mapInstanceRef = useRef<L.Map | null>(null);

  const effectiveLat = latitude || 21.028511;
  const effectiveLng = longitude || 105.854444;

  useEffect(() => {
    if (!mapContainerRef.current) return;
    if (mapInstanceRef.current) return;

    const map = L.map(mapContainerRef.current, {
      center: [effectiveLat, effectiveLng],
      zoom: 16,
      zoomControl: true,
      scrollWheelZoom: false,
    });

    L.tileLayer('https://{s}.tile.openstreetmap.fr/hot/{z}/{x}/{y}.png', {
      maxZoom: 19,
      subdomains: ['a', 'b'],
      attribution: '© OpenStreetMap contributors',
    }).addTo(map);

    mapInstanceRef.current = map;

    // Đặt ghim đỏ chính xác tại vị trí phòng
    const marker = L.marker([effectiveLat, effectiveLng], { icon: pinIcon }).addTo(map);
    if (address || roomName) {
      marker.bindPopup(
        `<div style="font-family: inherit; font-size: 13px; line-height: 1.4;">
          <strong style="color: #4F46E5;">${roomName || 'Vị trí phòng trọ'}</strong><br/>
          <span>${address || 'Địa chỉ phòng'}</span>
        </div>`
      ).openPopup();
    }

    setTimeout(() => {
      map.invalidateSize();
    }, 150);

    return () => {
      map.remove();
      mapInstanceRef.current = null;
    };
  }, [effectiveLat, effectiveLng, address, roomName]);

  const googleMapsUrl = `https://www.google.com/maps/search/?api=1&query=${effectiveLat},${effectiveLng}`;

  if (headless) {
    return (
      <div className="space-y-3">
        <div className="flex items-center justify-between gap-2">
          <span className="text-xs font-semibold text-stay-text-secondary uppercase tracking-wider">
            Vị trí phòng trọ trên bản đồ
          </span>
          <a
            href={googleMapsUrl}
            target="_blank"
            rel="noopener noreferrer"
            className="text-xs font-medium text-stay-primary hover:underline inline-flex items-center gap-1"
          >
            <span>Mở Google Maps</span>
            <ExternalLink className="w-3 h-3" />
          </a>
        </div>
        <div className="relative rounded-xl overflow-hidden border border-stay-border h-[300px]">
          <div ref={mapContainerRef} className="w-full h-full z-0" />
        </div>
      </div>
    );
  }

  return (
    <div
      className={
        embedded
          ? 'space-y-3 pt-4 border-t border-stay-border-subtle'
          : 'p-5 sm:p-6 rounded-xl bg-stay-card-bg border border-stay-border shadow-xs space-y-3'
      }
    >
      <div className="flex items-center justify-between pb-2 border-b border-stay-border-subtle">
        <h2 className="text-sm font-bold text-stay-text flex items-center gap-2 m-0">
          <MapPin className="w-4 h-4 text-stay-primary" />
          <span>Vị trí phòng trọ trên bản đồ</span>
        </h2>

        <a
          href={googleMapsUrl}
          target="_blank"
          rel="noopener noreferrer"
          className="text-xs font-medium text-stay-primary hover:underline flex items-center gap-1"
        >
          <span>Xem chỉ đường trên Google Maps</span>
          <ExternalLink className="w-3 h-3" />
        </a>
      </div>

      <div className="flex items-start gap-1.5 text-xs text-stay-text-secondary">
        <Navigation className="w-3.5 h-3.5 text-stay-primary shrink-0 mt-0.5" />
        <span>
          Địa chỉ chính xác: <strong className="text-stay-text">{address || 'Chưa cập nhật địa chỉ chi tiết'}</strong>
        </span>
      </div>

      <div className="relative rounded-xl overflow-hidden border border-stay-border h-[280px]">
        <div ref={mapContainerRef} className="w-full h-full z-0" />
      </div>
    </div>
  );
};
