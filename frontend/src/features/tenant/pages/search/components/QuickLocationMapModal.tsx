import React, { useEffect, useRef, useState } from 'react';
import { Modal, Button, message } from 'antd';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import { LocateFixed } from 'lucide-react';
import { VIETNAM_BOUNDS } from '@/shared/components/ui/LeafletMap';
import { HOANG_SA_CENTER, TRUONG_SA_CENTER } from '@/shared/constants/vietnamIslands';
import {
  findClosestWardByCoords,
  getProvinceById,
  getWardById,
} from '@/shared/constants/vietnamLocations';
import { MAP_TILE_URL } from '@/shared/constants/mapConfig';

export interface QuickLocationMapModalProps {
  open: boolean;
  initialProvinceId?: number;
  initialWardId?: number;
  onCancel: () => void;
  onSelect: (result: {
    provinceId: number;
    wardId: number;
    provinceName: string;
    wardName: string;
  }) => void;
}

const DEFAULT_CENTER: [number, number] = [21.0285, 105.8048];

export const QuickLocationMapModal: React.FC<QuickLocationMapModalProps> = ({
  open,
  initialProvinceId,
  initialWardId,
  onCancel,
  onSelect,
}) => {
  const mapContainerRef = useRef<HTMLDivElement>(null);
  const mapRef = useRef<L.Map | null>(null);
  const onSelectRef = useRef(onSelect);
  onSelectRef.current = onSelect;
  const [isLocating, setIsLocating] = useState(false);

  const handleLocateMe = () => {
    if (!navigator.geolocation) {
      message.warning('Trình duyệt không hỗ trợ định vị.');
      return;
    }
    const map = mapRef.current;
    if (!map) return;

    setIsLocating(true);
    navigator.geolocation.getCurrentPosition(
      ({ coords: { latitude, longitude } }) => {
        setIsLocating(false);
        map.setView([latitude, longitude], 14);
      },
      (err) => {
        setIsLocating(false);
        message.warning(
          err.code === err.PERMISSION_DENIED
            ? 'Vui lòng cấp quyền truy cập vị trí trên trình duyệt.'
            : 'Không thể lấy vị trí hiện tại.'
        );
      },
      { enableHighAccuracy: true, timeout: 8000 }
    );
  };

  useEffect(() => {
    if (!open) {
      if (mapRef.current) {
        mapRef.current.remove();
        mapRef.current = null;
      }
      return;
    }

    let resizeObserver: ResizeObserver | null = null;

    const timer = setTimeout(() => {
      const container = mapContainerRef.current;
      if (!container) return;

      if ((container as any)._leaflet_id) {
        delete (container as any)._leaflet_id;
      }

      const selectedWard = getWardById(initialWardId);
      const selectedProv = getProvinceById(initialProvinceId);

      let initialCenter: [number, number] = DEFAULT_CENTER;
      let initialZoom = 13;

      if (selectedWard?.lat != null && selectedWard?.lng != null) {
        initialCenter = [selectedWard.lat, selectedWard.lng];
        initialZoom = 14;
      } else if (selectedProv?.lat != null && selectedProv?.lng != null) {
        initialCenter = [selectedProv.lat, selectedProv.lng];
        initialZoom = 11;
      }

      const map = L.map(container, {
        center: initialCenter,
        zoom: initialZoom,
        minZoom: 5,
        maxZoom: 19,
        maxBounds: VIETNAM_BOUNDS,
        maxBoundsViscosity: 1.0,
      });

      L.tileLayer(MAP_TILE_URL, {
        maxZoom: 19,
      }).addTo(map);

      const makeIslandIcon = (name: string) =>
        L.divIcon({
          className: 'stay-sovereignty-badge',
          html: `<span style="display:inline-flex;align-items:center;gap:4px;background:#dc2626;color:#fff;font-size:11px;font-weight:700;padding:2px 8px;border-radius:9999px;border:1px solid #fde047;white-space:nowrap;transform:translate(-50%,-50%);"><span style="color:#fde047;">★</span>${name}</span>`,
          iconSize: [0, 0],
          iconAnchor: [0, 0],
        });
      L.marker([HOANG_SA_CENTER.lat, HOANG_SA_CENTER.lng], {
        icon: makeIslandIcon(HOANG_SA_CENTER.name),
      }).addTo(map);
      L.marker([TRUONG_SA_CENTER.lat, TRUONG_SA_CENTER.lng], {
        icon: makeIslandIcon(TRUONG_SA_CENTER.name),
      }).addTo(map);

      map.on('click', (e: L.LeafletMouseEvent) => {
        const match = findClosestWardByCoords(e.latlng.lat, e.latlng.lng);
        if (match) {
          onSelectRef.current({
            provinceId: match.province.id,
            wardId: match.ward.id,
            provinceName: match.province.name,
            wardName: match.ward.name,
          });
        }
      });

      mapRef.current = map;

      resizeObserver = new ResizeObserver(() => map.invalidateSize());
      resizeObserver.observe(container);
      setTimeout(() => map.invalidateSize(), 150);
    }, 60);

    return () => {
      clearTimeout(timer);
      resizeObserver?.disconnect();
      if (mapRef.current) {
        mapRef.current.remove();
        mapRef.current = null;
      }
    };
  }, [open, initialProvinceId, initialWardId]);

  return (
    <Modal
      open={open}
      onCancel={onCancel}
      width={820}
      centered
      destroyOnClose
      footer={null}
      title={
        <div>
          <div className="font-semibold text-[15px] text-stay-text">
            Chọn khu vực trên bản đồ
          </div>
          <div className="text-xs font-normal text-stay-text-secondary mt-0.5">
            Nhấn 1 điểm bất kỳ trên bản đồ để tự động điền Tỉnh/TP và Phường/Xã
          </div>
        </div>
      }
    >
      <div className="relative rounded-lg overflow-hidden border border-stay-border bg-slate-100 h-[440px]">
        <div ref={mapContainerRef} className="w-full h-full z-0 cursor-crosshair" />

        <div className="absolute top-3 right-3 z-[400]">
          <Button
            size="small"
            icon={<LocateFixed className="w-3.5 h-3.5" />}
            loading={isLocating}
            onClick={handleLocateMe}
            className="!rounded-md !text-xs font-medium shadow-sm"
          >
            Vị trí của tôi
          </Button>
        </div>
      </div>
    </Modal>
  );
};
