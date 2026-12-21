import React, { useMemo, useState } from 'react';
import { Checkbox, Input, InputNumber, Select } from 'antd';
import { MapPin, RotateCcw, Search, X } from 'lucide-react';
import { CircleZone } from '../types/roomSearch';
import { ROOM_AMENITIES } from '@/shared/constants/roomAmenities';
import {
  getProvinces,
  getWardsByProvinceId,
} from '@/shared/constants/vietnamLocations';

export interface RoomFilterValues {
  keyword: string;
  district: string;
  provinceId?: number;
  wardId?: number;
  minPrice?: number;
  maxPrice?: number;
  minArea?: number;
  maxArea?: number;
  amenities?: string[];
  zones: CircleZone[];
}

export interface RoomFilterSidebarProps {
  values: RoomFilterValues;
  onChange: (newValues: Partial<RoomFilterValues>) => void;
  onReset: () => void;
  onOpenDrawModal: () => void;
}

const DEFAULT_VISIBLE_AMENITIES = 6;

export const RoomFilterSidebar: React.FC<RoomFilterSidebarProps> = ({
  values,
  onChange,
  onReset,
  onOpenDrawModal,
}) => {
  const [showAllAmenities, setShowAllAmenities] = useState(false);

  const provinces = useMemo(() => getProvinces(), []);
  const availableWards = useMemo(
    () => (values.provinceId ? getWardsByProvinceId(values.provinceId) : []),
    [values.provinceId]
  );

  const activeFilterCount = useMemo(() => {
    let count = 0;
    if (values.keyword?.trim()) count++;
    if (values.provinceId) count++;
    if (values.wardId) count++;
    if (values.minPrice !== undefined || values.maxPrice !== undefined) count++;
    if (values.minArea !== undefined || values.maxArea !== undefined) count++;
    if (values.zones && values.zones.length > 0) count++;
    if (values.amenities && values.amenities.length > 0) count++;
    return count;
  }, [values]);

  const handleToggleAmenity = (key: string) => {
    const currentList = values.amenities || [];
    const isChecked = currentList.includes(key);
    const newList = isChecked
      ? currentList.filter((k) => k !== key)
      : [...currentList, key];
    onChange({ amenities: newList });
  };

  const displayedAmenities = showAllAmenities
    ? ROOM_AMENITIES
    : ROOM_AMENITIES.slice(0, DEFAULT_VISIBLE_AMENITIES);

  const zoneCount = values.zones?.length || 0;

  return (
    <aside className="bg-stay-card-bg border border-stay-border rounded-xl divide-y divide-stay-border-subtle">
      {/* Header */}
      <div className="px-4 py-3 flex items-center justify-between">
        <span className="text-[14px] font-semibold text-stay-text">Bộ lọc</span>
        <button
          type="button"
          onClick={onReset}
          disabled={activeFilterCount === 0}
          className={`text-xs inline-flex items-center gap-1 font-medium transition-colors ${activeFilterCount > 0
            ? 'text-stay-text-secondary hover:text-stay-primary cursor-pointer'
            : 'text-stay-text-muted opacity-50 cursor-not-allowed'
            }`}
        >
          <RotateCcw className="w-3.5 h-3.5" />
          <span>Đặt lại</span>
        </button>
      </div>

      {/* Từ khóa */}
      <div className="p-4">
        <Input
          prefix={<Search className="w-4 h-4 text-stay-text-muted" />}
          placeholder="Tên phòng, đường, tòa nhà..."
          value={values.keyword}
          onChange={(e) => onChange({ keyword: e.target.value })}
          allowClear
          style={{ height: 36 }}
          className="rounded-lg border-stay-border"
        />
      </div>

      {/* Khu vực & Khoanh vùng */}
      <div className="p-4 flex flex-col gap-2.5">
        <label className="block text-xs font-medium text-stay-text-secondary">
          Khu vực
        </label>
        <Select
          showSearch
          allowClear
          placeholder="Chọn Tỉnh / Thành phố"
          optionFilterProp="label"
          value={values.provinceId}
          onChange={(val) =>
            onChange({
              provinceId: val,
              wardId: undefined,
              district: val ? provinces.find((p) => p.id === val)?.name || '' : '',
            })
          }
          options={provinces.map((p) => ({ value: p.id, label: p.name }))}
          style={{ height: 36 }}
          className="w-full"
        />

        <Select
          showSearch
          allowClear
          disabled={!values.provinceId}
          placeholder="Chọn Phường / Xã"
          optionFilterProp="label"
          value={values.wardId}
          onChange={(val) => onChange({ wardId: val })}
          options={availableWards.map((w) => ({ value: w.id, label: w.name }))}
          style={{ height: 36 }}
          className="w-full"
        />

        <div className="flex items-center gap-2 pt-0.5">
          <button
            type="button"
            onClick={onOpenDrawModal}
            className={`flex-1 h-9 px-3 rounded-lg border text-[13px] font-medium flex items-center justify-center gap-1.5 transition-colors cursor-pointer ${zoneCount > 0
              ? 'border-stay-primary/40 bg-stay-primary-subtle text-stay-primary'
              : 'border-stay-border bg-stay-bg-app text-stay-text hover:border-stay-primary/50'
              }`}
          >
            <MapPin className="w-3.5 h-3.5 shrink-0" />
            <span className="truncate">
              {zoneCount > 0 ? `Đang chọn ${zoneCount} vùng` : 'Chọn trên bản đồ'}
            </span>
          </button>
          {zoneCount > 0 && (
            <button
              type="button"
              onClick={() => onChange({ zones: [] })}
              title="Xóa vùng đã vẽ"
              className="h-9 w-9 shrink-0 rounded-lg border border-stay-border text-stay-text-secondary hover:text-rose-600 hover:border-rose-300 flex items-center justify-center transition-colors cursor-pointer"
            >
              <X className="w-3.5 h-3.5" />
            </button>
          )}
        </div>
      </div>

      {/* Giá thuê */}
      <div className="p-4 space-y-2">
        <label className="block text-xs font-medium text-stay-text-secondary">
          Giá thuê (VNĐ / tháng)
        </label>
        <div className="flex items-center gap-2">
          <InputNumber
            min={0}
            step={500000}
            value={values.minPrice}
            formatter={(val) => `${val ?? ''}`.replace(/\B(?=(\d{3})+(?!\d))/g, '.')}
            parser={(val) => {
              const digits = val ? val.replace(/[^\d]/g, '') : '';
              return digits ? Number(digits) : (undefined as unknown as number);
            }}
            onChange={(val) => onChange({ minPrice: val ?? undefined })}
            placeholder="Từ"
            suffix={<span className="text-xs text-stay-text-muted">đ</span>}
            controls={false}
            style={{ height: 36 }}
            className="w-full !rounded-lg text-[13px] border-stay-border"
          />
          <span className="text-stay-text-muted text-xs shrink-0">–</span>
          <InputNumber
            min={0}
            step={500000}
            value={values.maxPrice}
            formatter={(val) => `${val ?? ''}`.replace(/\B(?=(\d{3})+(?!\d))/g, '.')}
            parser={(val) => {
              const digits = val ? val.replace(/[^\d]/g, '') : '';
              return digits ? Number(digits) : (undefined as unknown as number);
            }}
            onChange={(val) => onChange({ maxPrice: val ?? undefined })}
            placeholder="Đến"
            suffix={<span className="text-xs text-stay-text-muted">đ</span>}
            controls={false}
            style={{ height: 36 }}
            className="w-full !rounded-lg text-[13px] border-stay-border"
          />
        </div>
      </div>

      {/* Diện tích */}
      <div className="p-4 space-y-2">
        <label className="block text-xs font-medium text-stay-text-secondary">
          Diện tích (m²)
        </label>
        <div className="flex items-center gap-2">
          <InputNumber
            min={0}
            max={500}
            step={1}
            value={values.minArea}
            onChange={(val) => onChange({ minArea: val ?? undefined })}
            placeholder="Từ"
            suffix={<span className="text-xs text-stay-text-muted">m²</span>}
            controls={false}
            style={{ height: 36 }}
            className="w-full !rounded-lg text-[13px] border-stay-border"
          />
          <span className="text-stay-text-muted text-xs shrink-0">–</span>
          <InputNumber
            min={0}
            max={500}
            step={1}
            value={values.maxArea}
            onChange={(val) => onChange({ maxArea: val ?? undefined })}
            placeholder="Đến"
            suffix={<span className="text-xs text-stay-text-muted">m²</span>}
            controls={false}
            style={{ height: 36 }}
            className="w-full !rounded-lg text-[13px] border-stay-border"
          />
        </div>
      </div>

      {/* Tiện nghi */}
      <div className="p-4 space-y-2.5">
        <div className="flex items-center justify-between">
          <label className="text-xs font-medium text-stay-text-secondary">
            Tiện nghi
          </label>
          {(values.amenities?.length || 0) > 0 && (
            <span className="text-xs text-stay-primary font-medium">
              {values.amenities?.length} đã chọn
            </span>
          )}
        </div>

        <div className="grid grid-cols-2 gap-x-2.5 gap-y-2">
          {displayedAmenities.map((amenity) => {
            const isChecked = Boolean(values.amenities?.includes(amenity.key));
            return (
              <Checkbox
                key={amenity.key}
                checked={isChecked}
                onChange={() => handleToggleAmenity(amenity.key)}
                className="text-[13px] text-stay-text !m-0 leading-tight"
              >
                <span className="truncate">{amenity.name}</span>
              </Checkbox>
            );
          })}
        </div>

        {ROOM_AMENITIES.length > DEFAULT_VISIBLE_AMENITIES && (
          <button
            type="button"
            onClick={() => setShowAllAmenities((prev) => !prev)}
            className="text-xs font-medium text-stay-primary hover:underline cursor-pointer pt-0.5"
          >
            {showAllAmenities
              ? 'Thu gọn'
              : `Xem thêm (${ROOM_AMENITIES.length - DEFAULT_VISIBLE_AMENITIES})`}
          </button>
        )}
      </div>
    </aside>
  );
};

export default RoomFilterSidebar;
