import React, { useEffect, useRef } from 'react';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import { Compass, MapPin, Info } from 'lucide-react';

// Sửa lỗi nạp icon mặc định của Leaflet trong Vite
delete (L.Icon.Default.prototype as any)._getIconUrl;
L.Icon.Default.mergeOptions({
  iconRetinaUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon-2x.png',
  iconUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon.png',
  shadowUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-shadow.png',
});

interface PostAreaCircleMapProps {
  latitude?: number;
  longitude?: number;
  radiusKm?: number;
  areaName?: string;
  district?: string;
  embedded?: boolean;
  headless?: boolean;
}

export const PostAreaCircleMap: React.FC<PostAreaCircleMapProps> = ({
  latitude,
  longitude,
  radiusKm = 3,
  areaName,
  district,
  embedded = false,
  headless = false,
}) => {
  const mapContainerRef = useRef<HTMLDivElement>(null);
  const mapInstanceRef = useRef<L.Map | null>(null);

  useEffect(() => {
    if (!mapContainerRef.current) return;
    if (mapInstanceRef.current) return;

    // Tọa độ tâm: dùng giá trị bài đăng hoặc mặc định Hà Nội
    const centerLat = latitude || 21.028511;
    const centerLng = longitude || 105.854444;

    const map = L.map(mapContainerRef.current, {
      center: [centerLat, centerLng],
      zoom: 13,
      zoomControl: true,
      scrollWheelZoom: false, // Tránh cuộn trang bị kẹt
    });

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19,
      attribution: '© OpenStreetMap contributors',
    }).addTo(map);

    mapInstanceRef.current = map;

    // Đặt marker tại tâm
    const marker = L.marker([centerLat, centerLng]).addTo(map);
    marker.bindPopup(`<b>${areaName || district || 'Khu vực tìm trọ'}</b><br/>Tâm khu vực tìm kiếm`);

    // Vẽ duy nhất 1 vòng tròn bán kính tìm kiếm
    const circle = L.circle([centerLat, centerLng], {
      radius: radiusKm * 1000,
      color: '#4F46E5',
      weight: 2,
      fillColor: '#4F46E5',
      fillOpacity: 0.18,
    }).addTo(map);

    circle.bindTooltip(`Bán kính tìm trọ: ${radiusKm} km`, {
      permanent: true,
      direction: 'center',
    });

    // Fit bounds nhẹ để nhìn thấy toàn bộ vòng tròn
    map.fitBounds(circle.getBounds(), { padding: [30, 30] });

    setTimeout(() => {
      map.invalidateSize();
    }, 150);

    return () => {
      map.remove();
      mapInstanceRef.current = null;
    };
  }, [latitude, longitude, radiusKm, areaName, district]);

  if (headless) {
    return (
      <div className="space-y-3">
        <div className="flex items-center justify-between gap-2">
          <span className="text-xs font-semibold text-stay-text-secondary uppercase tracking-wider">
            Khu vực tìm kiếm bạn ở ghép
          </span>
          <span className="text-xs text-stay-text-secondary">
            Bán kính: <strong className="font-medium text-stay-text">{radiusKm} km</strong>
          </span>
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
          <Compass className="w-4 h-4 text-stay-primary" />
          <span>Vùng tìm kiếm bạn cùng thuê quanh khu vực</span>
        </h2>
        <span className="text-xs text-stay-text-secondary">
          Bán kính quét: <strong className="text-stay-primary">{radiusKm} km</strong>
        </span>
      </div>

      <div className="flex items-center gap-1.5 text-xs text-stay-text-secondary">
        <MapPin className="w-3.5 h-3.5 text-stay-primary shrink-0" />
        <span>Khu vực mong muốn: <strong>{areaName || district || 'Hà Nội'}</strong></span>
      </div>

      <div className="relative rounded-xl overflow-hidden border border-stay-border h-[280px]">
        <div ref={mapContainerRef} className="w-full h-full z-0" />
        <div className="absolute bottom-2 left-2 z-10 bg-stay-card-bg/90 backdrop-blur-xs px-2.5 py-1.5 rounded-lg border border-stay-border text-[11px] text-stay-text-secondary flex items-center gap-1.5 shadow-xs pointer-events-none">
          <Info className="w-3.5 h-3.5 text-stay-primary" />
          <span>Bản đồ khoanh vùng tìm bạn ở ghép trong phạm vi {radiusKm} km</span>
        </div>
      </div>
    </div>
  );
};
