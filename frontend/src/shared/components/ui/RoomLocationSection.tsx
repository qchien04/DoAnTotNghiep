import React, { useState, useEffect, useRef, useCallback, useMemo } from 'react';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import { Form, Input, Select, Tooltip, Spin, message, FormInstance } from 'antd';
import { LocateFixed, Loader2, HelpCircle } from 'lucide-react';
import { VIETNAM_BOUNDS } from './LeafletMap';
import {
  getProvinces,
  getWardsByProvinceId,
  getProvinceById,
  getWardById,
  getProvinceName,
  getWardName,
  isValidWardForProvince,
} from '@/shared/constants/vietnamLocations';
import { reverseGeocodeLocation, removeAccents } from '@/shared/utils/locationGeocode';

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

export interface RoomLocationSectionProps {
  form: FormInstance;
  title?: string;
  tooltipNotice?: string;
  disabled?: boolean;
  disabledNotice?: string;
  initialLat?: number;
  initialLng?: number;
  initialProvinceId?: number;
  initialWardId?: number;
  mapHeight?: string;
}

export const RoomLocationSection: React.FC<RoomLocationSectionProps> = ({
  form,
  title = 'Vị trí trên bản đồ & địa chỉ phòng',
  tooltipNotice = 'Chọn vị trí phòng trên bản đồ hoặc tìm theo Tỉnh/TP, Phường/Xã để hệ thống định vị chính xác',
  disabled = false,
  disabledNotice,
  initialLat = 21.0285,
  initialLng = 105.8048,
  initialProvinceId = 1,
  initialWardId,
  mapHeight = '260px',
}) => {
  const [currentCoords, setCurrentCoords] = useState<{ lat: number; lng: number }>({
    lat: initialLat,
    lng: initialLng,
  });
  const [isGeolocating, setIsGeolocating] = useState(false);
  const [isReverseGeocoding, setIsReverseGeocoding] = useState(false);
  const [selectedProvinceId, setSelectedProvinceId] = useState<number | null>(initialProvinceId);
  const [customWard, setCustomWard] = useState<{ id: number; name: string } | null>(
    initialWardId && isValidWardForProvince(initialWardId, initialProvinceId)
      ? { id: initialWardId, name: getWardName(initialWardId) }
      : null
  );

  const provinces = useMemo(() => getProvinces(), []);
  const availableWards = useMemo(
    () => (selectedProvinceId ? getWardsByProvinceId(selectedProvinceId) : []),
    [selectedProvinceId]
  );

  const wardOptions = useMemo(() => {
    const list = availableWards.map((w) => ({ value: w.id, label: w.name }));
    if (
      customWard &&
      selectedProvinceId &&
      customWard.name &&
      isValidWardForProvince(customWard.id, selectedProvinceId)
    ) {
      const idx = list.findIndex((w) => w.value === customWard.id);
      if (idx !== -1) {
        list[idx] = { value: customWard.id, label: customWard.name };
      } else {
        list.unshift({ value: customWard.id, label: customWard.name });
      }
    }
    return list;
  }, [availableWards, customWard, selectedProvinceId]);

  const mapContainerRef = useRef<HTMLDivElement>(null);
  const mapInstanceRef = useRef<L.Map | null>(null);
  const markerRef = useRef<L.Marker | null>(null);

  // Reverse geocode để nhận diện địa chỉ từ toạ độ
  const reverseGeocode = useCallback(
    async (lat: number, lng: number) => {
      setIsReverseGeocoding(true);
      try {
        const result = await reverseGeocodeLocation(lat, lng);
        setSelectedProvinceId(result.provinceId);
        if (result.wardId) {
          setCustomWard({ id: result.wardId, name: result.wardName });
        }
        form.setFieldsValue({
          latitude: lat,
          longitude: lng,
          provinceId: result.provinceId,
          province: result.provinceName,
          wardId: result.wardId,
          ward: result.wardName,
          city: result.city,
          district: result.district,
          addressDetail: result.displayName,
        });
      } catch {
        // bỏ qua lỗi mạng
      } finally {
        setIsReverseGeocoding(false);
      }
    },
    [form]
  );

  // Đồng bộ khi prop initial thay đổi (ví dụ khi load dữ liệu sửa phòng)
  useEffect(() => {
    if (initialProvinceId && initialProvinceId !== selectedProvinceId) {
      setSelectedProvinceId(initialProvinceId);
    }
    if (initialWardId && isValidWardForProvince(initialWardId, initialProvinceId)) {
      const wName = getWardName(initialWardId);
      setCustomWard(wName ? { id: initialWardId, name: wName } : null);
    } else {
      setCustomWard(null);
    }
    if (initialLat && initialLng && (initialLat !== currentCoords.lat || initialLng !== currentCoords.lng)) {
      setCurrentCoords({ lat: initialLat, lng: initialLng });
      if (mapInstanceRef.current && markerRef.current) {
        mapInstanceRef.current.setView([initialLat, initialLng], 15);
        markerRef.current.setLatLng([initialLat, initialLng]);
      }
    }
  }, [initialLat, initialLng, initialProvinceId, initialWardId]);

  // Khởi tạo bản đồ Leaflet
  useEffect(() => {
    const timer = setTimeout(() => {
      if (!mapContainerRef.current) return;

      if ((mapContainerRef.current as any)._leaflet_id) {
        delete (mapContainerRef.current as any)._leaflet_id;
      }

      const initialPos: [number, number] = [currentCoords.lat, currentCoords.lng];

      const map = L.map(mapContainerRef.current, {
        center: initialPos,
        zoom: 15,
        minZoom: 5,
        maxZoom: 19,
        maxBounds: VIETNAM_BOUNDS,
        maxBoundsViscosity: 1.0,
        zoomControl: true,
      });

      L.tileLayer('https://{s}.tile.openstreetmap.fr/hot/{z}/{x}/{y}.png', {
        maxZoom: 19,
        subdomains: ['a', 'b'],
      }).addTo(map);

      const marker = L.marker(initialPos, {
        icon: pinIcon,
        draggable: !disabled,
      }).addTo(map);

      if (!disabled) {
        marker.on('dragend', () => {
          const latLng = marker.getLatLng();
          const newCoords = { lat: Number(latLng.lat.toFixed(7)), lng: Number(latLng.lng.toFixed(7)) };
          setCurrentCoords(newCoords);
          form.setFieldsValue({ latitude: newCoords.lat, longitude: newCoords.lng });
          reverseGeocode(newCoords.lat, newCoords.lng);
        });

        map.on('click', (e: L.LeafletMouseEvent) => {
          const newCoords = { lat: Number(e.latlng.lat.toFixed(7)), lng: Number(e.latlng.lng.toFixed(7)) };
          setCurrentCoords(newCoords);
          marker.setLatLng(e.latlng);
          form.setFieldsValue({ latitude: newCoords.lat, longitude: newCoords.lng });
          reverseGeocode(newCoords.lat, newCoords.lng);
        });
      }

      mapInstanceRef.current = map;
      markerRef.current = marker;

      map.invalidateSize();
    }, 200);

    const timer2 = setTimeout(() => {
      if (mapInstanceRef.current) {
        mapInstanceRef.current.invalidateSize();
      }
    }, 450);

    return () => {
      clearTimeout(timer);
      clearTimeout(timer2);
      if (mapInstanceRef.current) {
        mapInstanceRef.current.remove();
        mapInstanceRef.current = null;
      }
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [disabled]);

  // Nút GPS lấy vị trí hiện tại
  const handleGetQuickLocation = () => {
    if (disabled) return;
    if (!navigator.geolocation) {
      message.error('Trình duyệt không hỗ trợ định vị GPS.');
      return;
    }
    setIsGeolocating(true);
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setIsGeolocating(false);
        const lat = Number(pos.coords.latitude.toFixed(7));
        const lng = Number(pos.coords.longitude.toFixed(7));

        setCurrentCoords({ lat, lng });
        form.setFieldsValue({ latitude: lat, longitude: lng });

        if (mapInstanceRef.current && markerRef.current) {
          mapInstanceRef.current.flyTo([lat, lng], 17, { duration: 1.0 });
          markerRef.current.setLatLng([lat, lng]);
        }

        reverseGeocode(lat, lng);
        message.success('Đã xác định vị trí hiện tại thành công!');
      },
      (err) => {
        setIsGeolocating(false);
        message.warning(
          err.code === 1 ? 'Vui lòng cấp quyền truy cập vị trí trên trình duyệt.' : 'Không thể lấy vị trí hiện tại.'
        );
      },
      { enableHighAccuracy: true, timeout: 8000 }
    );
  };

  return (
    <div className="pt-1">
      <div className="flex items-center justify-between mb-2">
        <div className="flex items-center gap-1.5">
          <span className="font-semibold text-stay-text text-sm">{title}</span>
          {tooltipNotice && (
            <Tooltip title={tooltipNotice}>
              <HelpCircle className="w-3.5 h-3.5 text-stay-text-muted hover:text-stay-primary cursor-pointer inline" />
            </Tooltip>
          )}
        </div>
        {isReverseGeocoding ? (
          <span className="text-[11px] text-stay-primary flex items-center gap-1 font-normal">
            <Spin size="small" /> Đang nhận diện khu vực...
          </span>
        ) : (
          <span className="text-[11px] text-emerald-600 dark:text-emerald-400 font-medium">
          </span>
        )}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-4 items-start">
        {/* CỘT 1 (TỶ LỆ ~60%): BẢN ĐỒ LEAFLET ĐỂ CHỌN VỊ TRÍ */}
        <div className="lg:col-span-7">
          <div className="relative rounded-xl overflow-hidden border border-stay-border shadow-inner bg-stay-bg-app">
            <div ref={mapContainerRef} style={{ width: '100%', height: mapHeight }} className="z-0" />

            {!disabled && (
              <Tooltip title="Định vị vị trí hiện tại của bạn" placement="left">
                <button
                  type="button"
                  onClick={handleGetQuickLocation}
                  disabled={isGeolocating}
                  className="absolute bottom-3 right-3 z-[500] w-9 h-9 bg-stay-card-bg hover:bg-stay-bg-app text-stay-primary rounded-xl shadow-lg border border-stay-border flex items-center justify-center transition-all duration-200 hover:scale-105 active:scale-95 cursor-pointer disabled:opacity-60"
                  aria-label="Vị trí hiện tại"
                >
                  {isGeolocating ? (
                    <Loader2 className="w-4 h-4 animate-spin text-stay-primary" />
                  ) : (
                    <LocateFixed className="w-4 h-4 text-stay-primary" />
                  )}
                </button>
              </Tooltip>
            )}

            {isGeolocating && (
              <div className="absolute inset-0 bg-stay-card-bg/70 backdrop-blur-xs flex items-center justify-center z-50">
                <Spin tip="Đang lấy tọa độ GPS..." />
              </div>
            )}
          </div>
          <p className="text-[11px] text-stay-text-muted mt-1.5">
            {disabled
              ? 'Vị trí này được kế thừa tự động và không thể chỉnh sửa trực tiếp.'
              : ''}
          </p>
        </div>

        {/* CỘT 2 (TỶ LỆ ~40%): CÁC Ô SELECT & INPUT ĐỊA CHỈ */}
        <div className="lg:col-span-5 space-y-2.5">
          {disabled && disabledNotice && (
            <div className="p-2 rounded-lg bg-stay-primary-subtle border border-stay-primary/20 text-stay-primary text-xs flex items-center gap-1.5 font-medium">
              <span>{disabledNotice}</span>
            </div>
          )}

          <Form.Item
            label={<span className="font-semibold text-stay-text text-xs">Tỉnh / Thành phố</span>}
            name="provinceId"
            rules={[{ required: true, message: 'Vui lòng chọn Tỉnh / TP' }]}
            className="mb-2"
            initialValue={initialProvinceId}
          >
            <Select
              showSearch
              disabled={disabled}
              placeholder="Chọn Tỉnh / Thành phố"
              optionFilterProp="label"
              filterOption={(input, option) =>
                removeAccents(String(option?.label ?? '')).includes(removeAccents(input))
              }
              className="w-full h-9"
              options={provinces.map((p) => ({ value: p.id, label: p.name }))}
              onChange={(val) => {
                setSelectedProvinceId(val);
                setCustomWard(null);
                const provName = getProvinceName(val);
                form.setFieldsValue({
                  wardId: undefined,
                  province: provName,
                  ward: '',
                  city: provName,
                  district: '',
                });

                const p = getProvinceById(val);
                if (p && p.lat && p.lng) {
                  setCurrentCoords({ lat: p.lat, lng: p.lng });
                  form.setFieldsValue({
                    latitude: p.lat,
                    longitude: p.lng,
                    addressDetail: p.name,
                  });
                  if (mapInstanceRef.current && markerRef.current) {
                    mapInstanceRef.current.flyTo([p.lat, p.lng], 13, { duration: 1.0 });
                    markerRef.current.setLatLng([p.lat, p.lng]);
                  }
                }
              }}
            />
          </Form.Item>

          <Form.Item
            label={<span className="font-semibold text-stay-text text-xs">Phường / Xã</span>}
            name="wardId"
            className="mb-2"
            initialValue={
              isValidWardForProvince(initialWardId, initialProvinceId) ? initialWardId : undefined
            }
          >
            <Select
              showSearch
              allowClear
              disabled={disabled || !selectedProvinceId}
              placeholder={selectedProvinceId ? 'Chọn Phường / Xã' : 'Vui lòng chọn Tỉnh / TP trước'}
              optionFilterProp="label"
              filterOption={(input, option) =>
                removeAccents(String(option?.label ?? '')).includes(removeAccents(input))
              }
              className="w-full h-9"
              options={wardOptions}
              onChange={(val) => {
                const w = getWardById(val);
                const provName = getProvinceName(selectedProvinceId);
                form.setFieldsValue({
                  ward: w ? w.name : '',
                  district: w ? w.name : '',
                });

                if (w && w.lat && w.lng) {
                  setCurrentCoords({ lat: w.lat, lng: w.lng });
                  form.setFieldsValue({
                    latitude: w.lat,
                    longitude: w.lng,
                    addressDetail: provName ? `${w.name}, ${provName}` : w.name,
                  });
                  if (mapInstanceRef.current && markerRef.current) {
                    mapInstanceRef.current.flyTo([w.lat, w.lng], 15, { duration: 1.0 });
                    markerRef.current.setLatLng([w.lat, w.lng]);
                  }
                }
              }}
            />
          </Form.Item>

          <Form.Item
            label={
              <div className="flex items-center justify-between w-full">
                <span className="font-semibold text-stay-text text-xs">Địa chỉ chi tiết</span>
                {isReverseGeocoding && (
                  <span className="text-[11px] text-stay-primary flex items-center gap-1 font-normal">
                    <Spin size="small" /> Đang nhận diện...
                  </span>
                )}
              </div>
            }
            name="addressDetail"
            rules={[{ required: true, message: 'Vui lòng nhập địa chỉ chi tiết' }]}
            className="mb-0"
          >
            <Input.TextArea
              rows={3}
              disabled={disabled}
              placeholder="Số nhà, ngõ/ngách, tên đường..."
              className="w-full p-2 text-xs rounded-lg"
            />
          </Form.Item>

          {/* Hidden fields nạp dữ liệu địa chính và tọa độ ngầm cho form payload */}
          <Form.Item name="province" noStyle>
            <input type="hidden" />
          </Form.Item>
          <Form.Item name="ward" noStyle>
            <input type="hidden" />
          </Form.Item>
          <Form.Item name="city" noStyle>
            <input type="hidden" />
          </Form.Item>
          <Form.Item name="district" noStyle>
            <input type="hidden" />
          </Form.Item>
          <Form.Item name="latitude" noStyle initialValue={initialLat}>
            <input type="hidden" />
          </Form.Item>
          <Form.Item name="longitude" noStyle initialValue={initialLng}>
            <input type="hidden" />
          </Form.Item>
        </div>
      </div>
    </div>
  );
};
