import React, { useEffect, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import { Button, Tooltip } from 'antd';
import { LocateFixed, Maximize2 } from 'lucide-react';
import { RoommatePost } from '@/shared/types/tenant';
import { SearchAreaValue } from '@/shared/components';
import { VIETNAM_BOUNDS } from '@/shared/components/ui/LeafletMap';
import { HOANG_SA_CENTER, TRUONG_SA_CENTER } from '@/shared/constants/vietnamIslands';

export interface RoommateBigMapProps {
  posts: RoommatePost[];
  mapArea?: SearchAreaValue | null;
  onPostClick?: (post: RoommatePost) => void;
  height?: string | number;
}

const DEFAULT_POST_IMAGE =
  'https://images.unsplash.com/photo-1522708323590-d24dbb6b0267?w=600&auto=format&fit=crop&q=80';

export const RoommateBigMap: React.FC<RoommateBigMapProps> = ({
  posts,
  mapArea,
  onPostClick,
  height = 'calc(100vh - 210px)',
}) => {
  const navigate = useNavigate();
  const mapContainerRef = useRef<HTMLDivElement>(null);
  const mapInstanceRef = useRef<L.Map | null>(null);
  const markersLayerRef = useRef<L.LayerGroup | null>(null);
  const areaLayerRef = useRef<L.LayerGroup | null>(null);

  // 1. Khởi tạo bản đồ
  useEffect(() => {
    if (!mapContainerRef.current) return;

    if ((mapContainerRef.current as any)._leaflet_id) {
      delete (mapContainerRef.current as any)._leaflet_id;
    }

    const defaultLat = mapArea?.latitude ? Number(mapArea.latitude) : 21.0285;
    const defaultLng = mapArea?.longitude ? Number(mapArea.longitude) : 105.8048;

    const map = L.map(mapContainerRef.current, {
      center: [defaultLat, defaultLng],
      zoom: 13,
      minZoom: 5,
      maxZoom: 19,
      maxBounds: VIETNAM_BOUNDS,
      maxBoundsViscosity: 1.0,
      zoomControl: true,
    });

    L.tileLayer('https://{s}.tile.openstreetmap.fr/hot/{z}/{x}/{y}.png', {
      maxZoom: 19,
      subdomains: ['a', 'b', 'c'],
    }).addTo(map);

    // Layer chủ quyền Hoàng Sa & Trường Sa
    const islandsGroup = L.layerGroup().addTo(map);
    const makeSovereigntyIcon = (name: string) =>
      L.divIcon({
        className: 'stay-sovereignty-badge',
        html: `
          <div style="
            display: inline-flex;
            align-items: center;
            gap: 4px;
            background: rgba(220, 38, 38, 0.95);
            color: #ffffff;
            font-size: 11px;
            font-weight: 800;
            padding: 3px 8px;
            border-radius: 9999px;
            box-shadow: 0 2px 8px rgba(0,0,0,0.35);
            border: 1.5px solid #fde047;
            white-space: nowrap;
            transform: translate(-50%, -50%);
          ">
            <span style="color: #fde047; font-size: 12px;">★</span>
            <span>${name}</span>
          </div>
        `,
        iconSize: [0, 0],
        iconAnchor: [0, 0],
      });

    L.marker([HOANG_SA_CENTER.lat, HOANG_SA_CENTER.lng], {
      icon: makeSovereigntyIcon(HOANG_SA_CENTER.name),
    }).addTo(islandsGroup);

    L.marker([TRUONG_SA_CENTER.lat, TRUONG_SA_CENTER.lng], {
      icon: makeSovereigntyIcon(TRUONG_SA_CENTER.name),
    }).addTo(islandsGroup);

    const areaLayer = L.layerGroup().addTo(map);
    areaLayerRef.current = areaLayer;

    const markersLayer = L.layerGroup().addTo(map);
    markersLayerRef.current = markersLayer;

    mapInstanceRef.current = map;

    // ResizeObserver giữ kích thước chính xác khi toggle mode
    const resizeObserver = new ResizeObserver(() => {
      if (mapInstanceRef.current) {
        mapInstanceRef.current.invalidateSize();
      }
    });
    if (mapContainerRef.current) {
      resizeObserver.observe(mapContainerRef.current);
    }

    setTimeout(() => {
      map.invalidateSize();
    }, 200);

    return () => {
      resizeObserver.disconnect();
      map.remove();
      mapInstanceRef.current = null;
    };
  }, []);

  // 2. Vẽ vòng tròn bán kính quét (nếu có mapArea)
  useEffect(() => {
    const layer = areaLayerRef.current;
    if (!layer) return;

    layer.clearLayers();

    if (mapArea?.latitude && mapArea?.longitude) {
      const lat = Number(mapArea.latitude);
      const lng = Number(mapArea.longitude);
      const radiusMeters = (Number(mapArea.radiusKm) || 3) * 1000;

      const circle = L.circle([lat, lng], {
        radius: radiusMeters,
        color: '#4F46E5',
        weight: 2,
        dashArray: '4, 4',
        fillColor: '#818CF8',
        fillOpacity: 0.18,
      });

      circle.bindTooltip(`Vùng quét: ${mapArea.radiusKm} km`, {
        direction: 'center',
        permanent: false,
      });

      layer.addLayer(circle);

      // Tâm vòng tròn
      const centerMarker = L.circleMarker([lat, lng], {
        radius: 6,
        color: '#ffffff',
        weight: 2,
        fillColor: '#4F46E5',
        fillOpacity: 1,
      });
      layer.addLayer(centerMarker);
    }
  }, [mapArea]);

  // 3. Vẽ markers các bài đăng tìm bạn
  useEffect(() => {
    const layer = markersLayerRef.current;
    const map = mapInstanceRef.current;
    if (!layer || !map) return;

    layer.clearLayers();

    const validPosts = posts.filter((p) => {
      const lat = Number(p.latitude ?? p.room?.latitude);
      const lng = Number(p.longitude ?? p.room?.longitude);
      return !isNaN(lat) && !isNaN(lng) && lat !== 0 && lng !== 0;
    });

    const bounds = L.latLngBounds([]);

    validPosts.forEach((post) => {
      const lat = Number(post.latitude ?? post.room?.latitude);
      const lng = Number(post.longitude ?? post.room?.longitude);
      bounds.extend([lat, lng]);

      const priceNum = Number(post.sharePrice || 0);
      const priceText =
        priceNum >= 1000000
          ? `${(priceNum / 1000000).toFixed(1).replace(/\.0$/, '')} tr`
          : `${Math.round(priceNum / 1000)}k`;

      const isHasRoom = post.postType === 'HAS_ROOM' || Boolean(post.room);
      const bgColor = isHasRoom ? '#4F46E5' : '#059669';

      const pricePillIcon = L.divIcon({
        className: 'roommate-price-marker',
        html: `
          <div style="
            display: inline-flex;
            align-items: center;
            gap: 4px;
            background: ${bgColor};
            color: #ffffff;
            padding: 3px 8px;
            border-radius: 9999px;
            font-size: 11px;
            font-weight: 700;
            box-shadow: 0 4px 10px rgba(0,0,0,0.3);
            border: 2px solid #ffffff;
            cursor: pointer;
            white-space: nowrap;
            transform: translate(-50%, -50%);
            transition: transform 0.15s ease;
          ">
            <span>${priceText}</span>
          </div>
        `,
        iconSize: [0, 0],
        iconAnchor: [0, 0],
      });

      const marker = L.marker([lat, lng], { icon: pricePillIcon });

      const coverImg =
        post.imageUrls?.[0] ||
        post.room?.coverImageUrl ||
        post.room?.imageUrls?.[0] ||
        DEFAULT_POST_IMAGE;

      const popupContent = document.createElement('div');
      popupContent.style.width = '240px';
      popupContent.style.fontFamily = 'inherit';
      popupContent.innerHTML = `
        <div style="border-radius: 12px; overflow: hidden; background: white;">
          <div style="height: 115px; width: 100%; position: relative; overflow: hidden;">
            <img src="${coverImg}" style="width: 100%; height: 100%; object-fit: cover;" />
            <span style="position: absolute; top: 6px; left: 6px; background: ${bgColor}; color: white; font-size: 10px; font-weight: 700; padding: 2px 7px; border-radius: 6px;">
              ${isHasRoom ? 'Đã có phòng' : 'Tìm bạn cùng thuê'}
            </span>
            <span style="position: absolute; top: 6px; right: 6px; background: rgba(0,0,0,0.65); color: white; font-size: 10px; padding: 2px 6px; border-radius: 6px;">
              Cần ${post.neededRoommates} bạn
            </span>
          </div>
          <div style="padding: 10px;">
            <div style="font-weight: 700; font-size: 13px; color: #1E293B; margin-bottom: 4px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
              ${post.title}
            </div>
            <div style="font-size: 11px; color: #64748B; margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
              📍 ${post.areaName || post.district || 'Hà Nội'}
            </div>
            <div style="font-size: 13px; font-weight: 800; color: #4F46E5; margin-bottom: 8px;">
              ${priceNum.toLocaleString()} đ <span style="font-size: 10px; font-weight: 500; color: #64748B;">/người</span>
            </div>
            <button id="view-post-${post.id}" style="
              width: 100%;
              background: #4F46E5;
              color: white;
              border: none;
              border-radius: 8px;
              padding: 6px 12px;
              font-size: 12px;
              font-weight: 600;
              cursor: pointer;
              transition: background 0.15s ease;
            ">
              Xem chi tiết
            </button>
          </div>
        </div>
      `;

      marker.bindPopup(popupContent, {
        maxWidth: 260,
        className: 'stay-room-map-popup',
      });

      marker.on('popupopen', () => {
        const btn = document.getElementById(`view-post-${post.id}`);
        if (btn) {
          btn.onclick = () => {
            if (onPostClick) {
              onPostClick(post);
            } else {
              navigate(`/roommates/${post.id}`);
            }
          };
        }
      });

      layer.addLayer(marker);
    });

    // Tự động căn góc nhìn vừa vặn các bài đăng
    if (validPosts.length > 0) {
      if (mapArea?.latitude && mapArea?.longitude) {
        map.setView([Number(mapArea.latitude), Number(mapArea.longitude)], 13);
      } else if (bounds.isValid()) {
        map.fitBounds(bounds, { padding: [50, 50], maxZoom: 15 });
      }
    }
  }, [posts, mapArea, navigate, onPostClick]);

  // Nút định vị vị trí người dùng
  const handleLocateMe = () => {
    const map = mapInstanceRef.current;
    if (!map) return;
    if ('geolocation' in navigator) {
      navigator.geolocation.getCurrentPosition(
        (pos) => {
          const lat = pos.coords.latitude;
          const lng = pos.coords.longitude;
          map.flyTo([lat, lng], 14, { duration: 1.2 });
        },
        () => {
          map.flyTo([21.0285, 105.8048], 13);
        }
      );
    }
  };

  // Nút khôi phục góc nhìn toàn cảnh
  const handleResetBounds = () => {
    const map = mapInstanceRef.current;
    if (!map) return;

    if (mapArea?.latitude && mapArea?.longitude) {
      map.flyTo([Number(mapArea.latitude), Number(mapArea.longitude)], 13, { duration: 1 });
      return;
    }

    const validPosts = posts.filter((p) => {
      const lat = Number(p.latitude ?? p.room?.latitude);
      const lng = Number(p.longitude ?? p.room?.longitude);
      return !isNaN(lat) && !isNaN(lng) && lat !== 0 && lng !== 0;
    });

    if (validPosts.length > 0) {
      const bounds = L.latLngBounds([]);
      validPosts.forEach((p) => {
        bounds.extend([
          Number(p.latitude ?? p.room?.latitude),
          Number(p.longitude ?? p.room?.longitude),
        ]);
      });
      map.fitBounds(bounds, { padding: [50, 50], maxZoom: 15 });
    } else {
      map.flyTo([21.0285, 105.8048], 13);
    }
  };

  return (
    <div
      className="relative rounded-2xl overflow-hidden border border-stay-border shadow-sm bg-stay-card-bg"
      style={{ height }}
    >
      <div ref={mapContainerRef} className="w-full h-full z-0" />

      {/* Cụm nút thao tác nhanh trên bản đồ */}
      <div className="absolute top-4 right-4 z-[400] flex flex-col gap-2">
        <Tooltip title="Vị trí của tôi" placement="left">
          <Button
            shape="circle"
            icon={<LocateFixed className="w-4 h-4 text-stay-primary" />}
            onClick={handleLocateMe}
            className="shadow-md border-stay-border bg-stay-card-bg hover:bg-stay-bg-app flex items-center justify-center"
          />
        </Tooltip>
        <Tooltip title="Xem toàn cảnh kết quả" placement="left">
          <Button
            shape="circle"
            icon={<Maximize2 className="w-4 h-4 text-stay-text" />}
            onClick={handleResetBounds}
            className="shadow-md border-stay-border bg-stay-card-bg hover:bg-stay-bg-app flex items-center justify-center"
          />
        </Tooltip>
      </div>

      {/* Thẻ tóm tắt dưới góc bản đồ */}
      <div className="absolute bottom-4 left-4 z-[400] bg-stay-card-bg/95 backdrop-blur-md px-3.5 py-2 rounded-xl border border-stay-border shadow-lg flex items-center gap-3 text-xs">
        <span className="text-stay-text-secondary">
          Hiển thị <strong className="text-stay-primary font-bold">{posts.length}</strong> bài đăng
        </span>
        <div className="flex items-center gap-2">
          <span className="inline-flex items-center gap-1 text-[11px] text-stay-text-secondary">
            <span className="w-2.5 h-2.5 rounded-full bg-[#4F46E5] inline-block"></span>
            Đã có phòng
          </span>
          <span className="inline-flex items-center gap-1 text-[11px] text-stay-text-secondary">
            <span className="w-2.5 h-2.5 rounded-full bg-[#059669] inline-block"></span>
            Tìm bạn cùng thuê
          </span>
        </div>
      </div>
    </div>
  );
};

export default RoommateBigMap;
