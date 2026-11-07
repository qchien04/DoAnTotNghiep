import React, { useEffect, useRef, useState, useCallback } from 'react';
import { Slider, Button, Tooltip, message } from 'antd';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import { LocateFixed, MapPin, RefreshCw } from 'lucide-react';
import { VIETNAM_BOUNDS } from './LeafletMap';

// Tọa độ mặc định: Trung tâm Hà Nội (Hồ Hoàn Kiếm)
const DEFAULT_CENTER: [number, number] = [21.028511, 105.854444];

// Marker tâm khu vực dạng SVG thuần (Không phụ thuộc mạng CDN unpkg)
const centerPinIcon = L.divIcon({
  className: 'stay-center-pin',
  html: `
    <div style="
      display: flex;
      align-items: center;
      justify-content: center;
      width: 32px;
      height: 32px;
      background: #4F46E5;
      border-radius: 50% 50% 50% 0;
      transform: rotate(-45deg);
      border: 2.5px solid #ffffff;
      box-shadow: 0 4px 12px rgba(0,0,0,0.35);
      cursor: grab;
    ">
      <div style="
        width: 10px;
        height: 10px;
        background: #ffffff;
        border-radius: 50%;
        transform: rotate(45deg);
      "></div>
    </div>
  `,
  iconSize: [32, 32],
  iconAnchor: [16, 32],
  popupAnchor: [0, -32],
});

export interface SearchAreaValue {
  latitude: number;
  longitude: number;
  radiusKm: number;
}

export interface MapPostMarker {
  id: string | number;
  latitude: number;
  longitude: number;
  title: string;
  sharePrice?: number;
  authorName?: string;
  roomAddress?: string;
}

export interface SearchAreaMapPickerProps {
  value?: SearchAreaValue;
  onChange?: (val: SearchAreaValue) => void;
  height?: number | string;
  markers?: MapPostMarker[];
  onMarkerClick?: (id: string | number) => void;
  showRadiusSlider?: boolean;
  className?: string;
}

export const SearchAreaMapPicker: React.FC<SearchAreaMapPickerProps> = ({
  value,
  onChange,
  height = 320,
  markers = [],
  onMarkerClick,
  showRadiusSlider = true,
  className = '',
}) => {
  const mapContainerRef = useRef<HTMLDivElement>(null);
  const mapInstanceRef = useRef<L.Map | null>(null);
  const circleRef = useRef<L.Circle | null>(null);
  const centerMarkerRef = useRef<L.Marker | null>(null);
  const postMarkersLayerRef = useRef<L.LayerGroup | null>(null);

  const [center, setCenter] = useState<[number, number]>(
    value?.latitude && value?.longitude
      ? [value.latitude, value.longitude]
      : DEFAULT_CENTER
  );
  const [radiusKm, setRadiusKm] = useState<number>(value?.radiusKm || 3);
  const [isLocating, setIsLocating] = useState(false);

  const heightCss = typeof height === 'number' ? `${height}px` : height;

  // Vẽ duy nhất 1 vòng tròn + 1 marker tại tâm trên bản đồ
  const drawSingleCircleOnMap = useCallback(
    (map: L.Map, lat: number, lng: number, radKm: number) => {
      if (circleRef.current) {
        map.removeLayer(circleRef.current);
        circleRef.current = null;
      }

      if (centerMarkerRef.current) {
        map.removeLayer(centerMarkerRef.current);
        centerMarkerRef.current = null;
      }

      // Marker tâm khu vực có thể kéo thả
      const newMarker = L.marker([lat, lng], {
        icon: centerPinIcon,
        draggable: true,
      }).addTo(map);

      newMarker.bindTooltip(`Tâm khu vực (${radKm} km)`, {
        permanent: false,
        direction: 'top',
      });

      newMarker.on('dragend', (e) => {
        const marker = e.target;
        const position = marker.getLatLng();
        setCenter([position.lat, position.lng]);
        drawSingleCircleOnMap(map, position.lat, position.lng, radKm);
        onChange?.({
          latitude: Number(position.lat.toFixed(6)),
          longitude: Number(position.lng.toFixed(6)),
          radiusKm: radKm,
        });
      });
      centerMarkerRef.current = newMarker;

      // Vòng tròn bán kính quét
      const newCircle = L.circle([lat, lng], {
        radius: radKm * 1000,
        color: '#4F46E5',
        weight: 2,
        fillColor: '#4F46E5',
        fillOpacity: 0.16,
      }).addTo(map);

      circleRef.current = newCircle;
    },
    [onChange]
  );

const calcDistanceKm = (lat1: number, lon1: number, lat2: number, lon2: number) => {
  const R = 6371;
  const dLat = ((lat2 - lat1) * Math.PI) / 180;
  const dLon = ((lon2 - lon1) * Math.PI) / 180;
  const a =
    Math.sin(dLat / 2) * Math.sin(dLat / 2) +
    Math.cos((lat1 * Math.PI) / 180) *
      Math.cos((lat2 * Math.PI) / 180) *
      Math.sin(dLon / 2) *
      Math.sin(dLon / 2);
  return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
};

  // Cập nhật marker danh sách bài đăng (nếu có)
  useEffect(() => {
    const map = mapInstanceRef.current;
    if (!map) return;

    if (!postMarkersLayerRef.current) {
      postMarkersLayerRef.current = L.layerGroup().addTo(map);
    }
    const layer = postMarkersLayerRef.current;
    layer.clearLayers();

    if (markers && markers.length > 0) {
      markers.forEach((m) => {
        if (!m.latitude || !m.longitude) return;

        const dist = calcDistanceKm(center[0], center[1], m.latitude, m.longitude);
        const isInRadius = dist <= radiusKm;

        const pinHtml = `
          <div style="
            background: ${isInRadius ? '#059669' : '#94A3B8'};
            opacity: ${isInRadius ? '1' : '0.6'};
            color: #fff;
            padding: 3px 6px;
            border-radius: 6px;
            font-size: 11px;
            font-weight: 600;
            box-shadow: ${isInRadius ? '0 3px 8px rgba(5,150,105,0.4)' : '0 1px 3px rgba(0,0,0,0.2)'};
            white-space: nowrap;
            border: 1.5px solid #fff;
            cursor: pointer;
            text-align: center;
            transform: ${isInRadius ? 'scale(1.05)' : 'scale(0.9)'};
            transition: all 0.2s ease;
          ">
            ${m.sharePrice ? `${(m.sharePrice / 1000000).toFixed(1)}tr` : 'Phòng'}
          </div>
        `;

        const icon = L.divIcon({
          className: 'custom-post-pin',
          html: pinHtml,
          iconSize: [40, 20],
          iconAnchor: [20, 10],
        });

        const postMarker = L.marker([m.latitude, m.longitude], { icon });
        postMarker.bindPopup(`
          <div style="font-size: 12px; line-height: 1.4;">
            <strong style="color: #111827; display: block; margin-bottom: 2px;">${m.title}</strong>
            ${m.sharePrice ? `<span style="color: #4F46E5; font-weight: 600;">${m.sharePrice.toLocaleString()} đ/tháng</span><br/>` : ''}
            ${m.roomAddress ? `<span style="color: #6B7280; font-size: 11px;">${m.roomAddress}</span><br/>` : ''}
            <span style="font-size: 10px; color: ${isInRadius ? '#059669' : '#EF4444'}; font-weight: 600;">
              ${isInRadius ? `✓ Cách tâm ${dist.toFixed(1)} km (Trong vùng)` : `✕ Cách tâm ${dist.toFixed(1)} km (Ngoài vùng)`}
            </span>
          </div>
        `);

        if (onMarkerClick) {
          postMarker.on('click', () => onMarkerClick(m.id));
        }

        postMarker.addTo(layer);
      });
    }
  }, [markers, onMarkerClick, center, radiusKm]);

  // Khởi tạo bản đồ với cơ chế tương thích Modal / Tabs
  useEffect(() => {
    if (!mapContainerRef.current) return;

    // Dọn dẹp bất kỳ ID Leaflet cũ nào để tránh lỗi "Map container is already initialized"
    if ((mapContainerRef.current as any)._leaflet_id) {
      delete (mapContainerRef.current as any)._leaflet_id;
    }

    const initialLat = value?.latitude || center[0] || DEFAULT_CENTER[0];
    const initialLng = value?.longitude || center[1] || DEFAULT_CENTER[1];

    let resizeObserver: ResizeObserver | null = null;
    let timer1: NodeJS.Timeout | null = null;
    let timer2: NodeJS.Timeout | null = null;
    let timer3: NodeJS.Timeout | null = null;

    // Trì hoãn nhẹ 50ms để container trong Modal tính toán layout xong
    const initTimer = setTimeout(() => {
      if (!mapContainerRef.current) return;

      const map = L.map(mapContainerRef.current, {
        center: [initialLat, initialLng],
        zoom: 13,
        minZoom: 5,
        maxZoom: 19,
        maxBounds: VIETNAM_BOUNDS,
        maxBoundsViscosity: 1.0,
        zoomControl: true,
      });

      // Dùng tile layer HOT ổn định, nhanh và không bị CORS trên localhost
      L.tileLayer('https://{s}.tile.openstreetmap.fr/hot/{z}/{x}/{y}.png', {
        maxZoom: 19,
        subdomains: ['a', 'b'],
        attribution: '© OpenStreetMap contributors',
      }).addTo(map);

      mapInstanceRef.current = map;

      // Click bản đồ: đặt tâm mới
      map.on('click', (e: L.LeafletMouseEvent) => {
        const { lat, lng } = e.latlng;
        setCenter([lat, lng]);
        drawSingleCircleOnMap(map, lat, lng, radiusKm);
        onChange?.({
          latitude: Number(lat.toFixed(6)),
          longitude: Number(lng.toFixed(6)),
          radiusKm,
        });
      });

      // Vẽ vòng tròn khởi tạo
      drawSingleCircleOnMap(map, initialLat, initialLng, radiusKm);

      // Theo dõi thay đổi kích thước container khi Modal fade-in hoặc resize
      resizeObserver = new ResizeObserver(() => {
        map.invalidateSize();
      });
      resizeObserver.observe(mapContainerRef.current);

      // Invalidate size định kỳ sau khi Modal kết thúc animation
      timer1 = setTimeout(() => map.invalidateSize(), 100);
      timer2 = setTimeout(() => map.invalidateSize(), 300);
      timer3 = setTimeout(() => map.invalidateSize(), 600);
    }, 50);

    return () => {
      clearTimeout(initTimer);
      if (timer1) clearTimeout(timer1);
      if (timer2) clearTimeout(timer2);
      if (timer3) clearTimeout(timer3);

      if (resizeObserver) {
        resizeObserver.disconnect();
      }

      if (mapInstanceRef.current) {
        mapInstanceRef.current.remove();
        mapInstanceRef.current = null;
      }

      if (mapContainerRef.current && (mapContainerRef.current as any)._leaflet_id) {
        delete (mapContainerRef.current as any)._leaflet_id;
      }
    };
  }, []);

  // Cập nhật khi value từ ngoài truyền vào thay đổi
  useEffect(() => {
    if (value?.latitude && value?.longitude && mapInstanceRef.current) {
      if (
        value.latitude !== center[0] ||
        value.longitude !== center[1] ||
        (value.radiusKm && value.radiusKm !== radiusKm)
      ) {
        const newLat = value.latitude;
        const newLng = value.longitude;
        const newRad = value.radiusKm || radiusKm;
        setCenter([newLat, newLng]);
        if (value.radiusKm) setRadiusKm(newRad);
        drawSingleCircleOnMap(mapInstanceRef.current, newLat, newLng, newRad);
      }
    }
  }, [value?.latitude, value?.longitude, value?.radiusKm, drawSingleCircleOnMap]);

  // Đổi bán kính
  const handleRadiusChange = (newRadius: number) => {
    setRadiusKm(newRadius);
    if (mapInstanceRef.current) {
      drawSingleCircleOnMap(mapInstanceRef.current, center[0], center[1], newRadius);
    }
    onChange?.({
      latitude: Number(center[0].toFixed(6)),
      longitude: Number(center[1].toFixed(6)),
      radiusKm: newRadius,
    });
  };

  // Định vị GPS
  const handleLocateMe = () => {
    if (!navigator.geolocation) {
      message.warning('Trình duyệt không hỗ trợ GPS');
      return;
    }

    setIsLocating(true);
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setIsLocating(false);
        const lat = pos.coords.latitude;
        const lng = pos.coords.longitude;
        setCenter([lat, lng]);
        if (mapInstanceRef.current) {
          mapInstanceRef.current.setView([lat, lng], 14);
          drawSingleCircleOnMap(mapInstanceRef.current, lat, lng, radiusKm);
        }
        onChange?.({
          latitude: Number(lat.toFixed(6)),
          longitude: Number(lng.toFixed(6)),
          radiusKm,
        });
      },
      (err) => {
        setIsLocating(false);
        message.warning('Không thể định vị: ' + err.message);
      },
      { timeout: 8000 }
    );
  };

  return (
    <div className={`space-y-2.5 ${className}`}>
      {/* Thanh điều khiển tối giản */}
      {showRadiusSlider && (
        <div className="flex items-center justify-between gap-3 p-2.5 rounded-xl bg-stay-bg-app border border-stay-border">
          <div className="flex items-center gap-1.5 shrink-0">
            <MapPin className="w-4 h-4 text-stay-primary" />
            <span className="text-xs font-semibold text-stay-text">Bán kính:</span>
            <span className="text-xs font-bold text-stay-primary px-2 py-0.5 rounded-md bg-stay-card-bg border border-stay-border">
              {radiusKm} km
            </span>
          </div>

          <div className="flex-1 max-w-xs min-w-[140px]">
            <Slider
              min={1}
              max={10}
              step={0.5}
              value={radiusKm}
              onChange={handleRadiusChange}
              className="m-0"
              tooltip={{ formatter: (val) => `${val} km` }}
            />
          </div>

          <Tooltip title="Định vị GPS">
            <Button
              size="small"
              icon={
                isLocating ? (
                  <RefreshCw className="w-3.5 h-3.5 animate-spin" />
                ) : (
                  <LocateFixed className="w-3.5 h-3.5 text-stay-primary" />
                )
              }
              onClick={handleLocateMe}
              loading={isLocating}
              className="rounded-lg text-xs"
            >
              Vị trí của tôi
            </Button>
          </Tooltip>
        </div>
      )}

      {/* Leaflet Map Container với chiều cao cố định chống sụt layout trong Modal */}
      <div
        className="relative rounded-xl overflow-hidden border border-stay-border shadow-2xs w-full bg-stay-bg-app"
        style={{ height: heightCss, minHeight: heightCss }}
      >
        <div
          ref={mapContainerRef}
          className="w-full h-full z-0"
          style={{ width: '100%', height: '100%', minHeight: heightCss }}
        />
      </div>
    </div>
  );
};
