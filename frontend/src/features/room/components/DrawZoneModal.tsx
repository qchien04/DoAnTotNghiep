import React, { useEffect, useRef, useState, useCallback } from 'react';
import { Modal, Button, message } from 'antd';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import { Pencil, Hand, Undo2, Trash2, LocateFixed, X } from 'lucide-react';
import { CircleZone, haversineDistance, formatRadius } from '../types/roomSearch';
import { VIETNAM_BOUNDS } from '@/shared/components/ui/LeafletMap';
import { HOANG_SA_CENTER, TRUONG_SA_CENTER } from '@/shared/constants/vietnamIslands';
import { MAP_TILE_URL, ensureLeafletDefaultIcons } from '@/shared/constants/mapConfig';

ensureLeafletDefaultIcons();

export interface DrawZoneModalProps {
  open: boolean;
  initialZones?: CircleZone[];
  onCancel: () => void;
  onApply: (zones: CircleZone[]) => void;
}

const DEFAULT_CENTER: [number, number] = [21.0285, 105.8048];
const ZONE_COLOR = '#2563EB';

export const DrawZoneModal: React.FC<DrawZoneModalProps> = ({
  open,
  initialZones = [],
  onCancel,
  onApply,
}) => {
  const mapContainerRef = useRef<HTMLDivElement>(null);
  const mapRef = useRef<L.Map | null>(null);
  const zonesLayerRef = useRef<L.LayerGroup | null>(null);
  const userMarkerRef = useRef<L.Marker | null>(null);

  const [zones, setZones] = useState<CircleZone[]>(initialZones);
  const [isPenActive, setIsPenActive] = useState<boolean>(true);
  const [isLocating, setIsLocating] = useState<boolean>(false);

  const isPenActiveRef = useRef<boolean>(true);
  isPenActiveRef.current = isPenActive;

  const isDrawingRef = useRef<boolean>(false);
  const startLatLngRef = useRef<L.LatLng | null>(null);
  const tempCircleRef = useRef<L.Circle | null>(null);

  useEffect(() => {
    if (open) {
      setZones(initialZones || []);
      setIsPenActive(true);
    } else {
      setIsPenActive(false);
      isDrawingRef.current = false;
    }
  }, [open, initialZones]);

  const syncMapInteraction = useCallback((drawing: boolean) => {
    const map = mapRef.current;
    if (!map) return;
    if (drawing) {
      map.dragging.disable();
      map.touchZoom.disable();
      map.doubleClickZoom.disable();
      map.boxZoom.disable();
    } else {
      map.dragging.enable();
      map.touchZoom.enable();
      map.doubleClickZoom.enable();
      map.boxZoom.enable();
    }
  }, []);

  useEffect(() => {
    syncMapInteraction(isPenActive);
  }, [isPenActive, syncMapInteraction]);

  const handleRemoveZone = useCallback((id: string) => {
    setZones((prev) => prev.filter((z) => z.id !== id));
  }, []);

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
        map.setView([latitude, longitude], 15);
        if (userMarkerRef.current) {
          userMarkerRef.current.setLatLng([latitude, longitude]);
        } else {
          const dotIcon = L.divIcon({
            className: 'user-gps-dot',
            html: `<div style="width:14px;height:14px;border-radius:50%;background:${ZONE_COLOR};border:2.5px solid #fff;box-shadow:0 1px 4px rgba(0,0,0,0.35);"></div>`,
            iconSize: [14, 14],
            iconAnchor: [7, 7],
          });
          userMarkerRef.current = L.marker([latitude, longitude], { icon: dotIcon })
            .bindPopup('Vị trí hiện tại')
            .addTo(map);
        }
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
      userMarkerRef.current = null;
      return;
    }

    let resizeObserver: ResizeObserver | null = null;
    let cleanupWindowListener: (() => void) | null = null;

    const timer = setTimeout(() => {
      const container = mapContainerRef.current;
      if (!container) return;

      if ((container as any)._leaflet_id) {
        delete (container as any)._leaflet_id;
      }

      const firstZone = initialZones?.[0];
      const initialCenter: [number, number] = firstZone
        ? [firstZone.latitude, firstZone.longitude]
        : DEFAULT_CENTER;

      const map = L.map(container, {
        center: initialCenter,
        zoom: 13,
        minZoom: 5,
        maxZoom: 19,
        maxBounds: VIETNAM_BOUNDS,
        maxBoundsViscosity: 1.0,
      });

      L.tileLayer(MAP_TILE_URL, {
        maxZoom: 19,
      }).addTo(map);

      // Nhãn chủ quyền Hoàng Sa, Trường Sa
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

      const zonesLayer = L.layerGroup().addTo(map);
      zonesLayerRef.current = zonesLayer;
      mapRef.current = map;
      syncMapInteraction(isPenActiveRef.current);

      map.on('mousedown', (e: L.LeafletMouseEvent) => {
        if (!isPenActiveRef.current) return;
        if (e.originalEvent && e.originalEvent.button !== 0) return;
        if (e.originalEvent) {
          L.DomEvent.stopPropagation(e.originalEvent);
          L.DomEvent.preventDefault(e.originalEvent);
        }

        isDrawingRef.current = true;
        startLatLngRef.current = e.latlng;

        if (tempCircleRef.current) {
          map.removeLayer(tempCircleRef.current);
          tempCircleRef.current = null;
        }

        const temp = L.circle(e.latlng, {
          radius: 5,
          color: ZONE_COLOR,
          weight: 2,
          dashArray: '5, 5',
          fillColor: ZONE_COLOR,
          fillOpacity: 0.18,
        }).addTo(map);
        temp
          .bindTooltip('0 m', {
            permanent: true,
            direction: 'center',
            className: 'zone-draw-radius-tip',
          })
          .openTooltip();
        tempCircleRef.current = temp;
      });

      map.on('mousemove', (e: L.LeafletMouseEvent) => {
        if (!isDrawingRef.current || !startLatLngRef.current || !tempCircleRef.current) return;
        const r = haversineDistance(
          startLatLngRef.current.lat,
          startLatLngRef.current.lng,
          e.latlng.lat,
          e.latlng.lng
        );
        tempCircleRef.current.setRadius(Math.max(r, 5));
        tempCircleRef.current.setTooltipContent(formatRadius(r));
      });

      const finishDrawing = (e?: L.LeafletMouseEvent) => {
        if (!isDrawingRef.current || !startLatLngRef.current) return;
        const start = startLatLngRef.current;
        isDrawingRef.current = false;
        startLatLngRef.current = null;

        const end = e ? e.latlng : start;
        const r = haversineDistance(start.lat, start.lng, end.lat, end.lng);

        if (tempCircleRef.current) {
          map.removeLayer(tempCircleRef.current);
          tempCircleRef.current = null;
        }

        if (r >= 30) {
          const newZone: CircleZone = {
            id: `zone_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
            latitude: start.lat,
            longitude: start.lng,
            radiusInMeters: Math.round(r),
          };
          setZones((prev) => [...prev, newZone]);
        }
      };

      map.on('mouseup', finishDrawing);
      const onWindowMouseUp = () => finishDrawing();
      window.addEventListener('mouseup', onWindowMouseUp);
      cleanupWindowListener = () => window.removeEventListener('mouseup', onWindowMouseUp);

      resizeObserver = new ResizeObserver(() => map.invalidateSize());
      resizeObserver.observe(container);
      setTimeout(() => map.invalidateSize(), 150);
    }, 60);

    return () => {
      clearTimeout(timer);
      resizeObserver?.disconnect();
      cleanupWindowListener?.();
      if (mapRef.current) {
        mapRef.current.remove();
        mapRef.current = null;
      }
    };
  }, [open, syncMapInteraction]);

  useEffect(() => {
    const layer = zonesLayerRef.current;
    if (!layer) return;
    layer.clearLayers();

    zones.forEach((zone, idx) => {
      const circle = L.circle([zone.latitude, zone.longitude], {
        radius: zone.radiusInMeters,
        color: ZONE_COLOR,
        weight: 2,
        fillColor: ZONE_COLOR,
        fillOpacity: 0.16,
      });

      const dot = L.marker([zone.latitude, zone.longitude], {
        icon: L.divIcon({
          className: 'zone-center-icon',
          html: `<div style="width:10px;height:10px;border-radius:50%;background:${ZONE_COLOR};border:2px solid #fff;"></div>`,
          iconSize: [10, 10],
          iconAnchor: [5, 5],
        }),
      });

      circle.bindTooltip(`Vùng #${idx + 1} (${formatRadius(zone.radiusInMeters)})`, {
        direction: 'top',
        offset: [0, -8],
      });

      const popup = document.createElement('div');
      popup.style.fontSize = '12px';
      popup.innerHTML = `
        <div style="font-weight:600;margin-bottom:4px;">Vùng #${idx + 1} · ${formatRadius(zone.radiusInMeters)}</div>
        <button id="del-zone-${zone.id}" style="background:#ef4444;color:#fff;border:none;border-radius:4px;padding:3px 8px;cursor:pointer;font-size:12px;">Xóa vùng này</button>
      `;
      popup.querySelector(`#del-zone-${zone.id}`)?.addEventListener('click', () => {
        handleRemoveZone(zone.id);
      });
      circle.bindPopup(popup);

      layer.addLayer(circle);
      layer.addLayer(dot);
    });
  }, [zones, handleRemoveZone]);

  return (
    <Modal
      open={open}
      title="Khoanh vùng tìm kiếm"
      onCancel={onCancel}
      footer={null}
      width={960}
      centered
      destroyOnClose
    >
      <div className="space-y-3 pt-1">
        {/* Thanh công cụ gọn trên bản đồ */}
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <div className="inline-flex rounded-lg border border-stay-border p-0.5 bg-stay-bg-app">
              <button
                type="button"
                onClick={() => setIsPenActive(true)}
                className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-md text-xs font-medium cursor-pointer transition-colors ${
                  isPenActive
                    ? 'bg-stay-primary text-white'
                    : 'text-stay-text-secondary hover:text-stay-text'
                }`}
              >
                <Pencil className="w-3.5 h-3.5" />
                Vẽ vùng
              </button>
              <button
                type="button"
                onClick={() => setIsPenActive(false)}
                className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-md text-xs font-medium cursor-pointer transition-colors ${
                  !isPenActive
                    ? 'bg-stay-primary text-white'
                    : 'text-stay-text-secondary hover:text-stay-text'
                }`}
              >
                <Hand className="w-3.5 h-3.5" />
                Kéo bản đồ
              </button>
            </div>
            <span className="text-xs text-stay-text-secondary hidden sm:inline">
              {isPenActive
                ? 'Nhấn giữ chuột và kéo để tạo vòng tròn'
                : 'Kéo hoặc phóng to để di chuyển bản đồ'}
            </span>
          </div>

          <div className="flex items-center gap-1.5">
            <Button
              size="small"
              icon={<Undo2 className="w-3.5 h-3.5" />}
              disabled={zones.length === 0}
              onClick={() => setZones((prev) => prev.slice(0, -1))}
            >
              Hoàn tác
            </Button>
            <Button
              size="small"
              danger
              icon={<Trash2 className="w-3.5 h-3.5" />}
              disabled={zones.length === 0}
              onClick={() => setZones([])}
            >
              Xóa hết
            </Button>
            <Button
              size="small"
              icon={<LocateFixed className="w-3.5 h-3.5" />}
              loading={isLocating}
              onClick={handleLocateMe}
            >
              Vị trí tôi
            </Button>
          </div>
        </div>

        {/* Khung bản đồ */}
        <div className="relative h-[480px] w-full rounded-lg overflow-hidden border border-stay-border bg-slate-100">
          <div
            ref={mapContainerRef}
            className="w-full h-full"
            style={{
              cursor: isPenActive ? 'crosshair' : 'grab',
              touchAction: 'none',
            }}
          />
        </div>

        {/* Danh sách vùng & nút xác nhận */}
        <div className="flex flex-wrap items-center justify-between gap-3 pt-1">
          <div className="flex flex-wrap items-center gap-1.5">
            <span className="text-xs text-stay-text-secondary">
              Đã chọn: <strong className="text-stay-text">{zones.length}</strong> vùng
            </span>
            {zones.map((zone, idx) => (
              <span
                key={zone.id}
                className="inline-flex items-center gap-1 px-2 py-0.5 rounded-md text-xs bg-stay-bg-app border border-stay-border text-stay-text"
              >
                <span>
                  #{idx + 1} · {formatRadius(zone.radiusInMeters)}
                </span>
                <button
                  type="button"
                  onClick={() => handleRemoveZone(zone.id)}
                  className="text-stay-text-muted hover:text-rose-500 cursor-pointer"
                  aria-label={`Xóa vùng ${idx + 1}`}
                >
                  <X className="w-3 h-3" />
                </button>
              </span>
            ))}
          </div>

          <div className="flex items-center gap-2 ml-auto">
            <Button onClick={onCancel}>Hủy</Button>
            <Button type="primary" onClick={() => onApply(zones)}>
              Áp dụng{zones.length > 0 ? ` (${zones.length})` : ''}
            </Button>
          </div>
        </div>
      </div>

      <style>{`
        .zone-draw-radius-tip {
          background: #1e293b !important;
          color: #ffffff !important;
          font-weight: 600 !important;
          font-size: 12px !important;
          border: none !important;
          border-radius: 6px !important;
          padding: 2px 8px !important;
        }
        .zone-draw-radius-tip::before {
          display: none !important;
        }
      `}</style>
    </Modal>
  );
};

export default DrawZoneModal;
