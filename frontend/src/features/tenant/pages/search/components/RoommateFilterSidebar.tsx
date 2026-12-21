import React, { useMemo } from 'react';
import { Checkbox, Input, InputNumber, Select } from 'antd';
import { MapPin, RotateCcw, Search, X } from 'lucide-react';
import { SearchAreaValue } from '@/shared/components';
import {
  getProvinces,
  getWardsByProvinceId,
} from '@/shared/constants/vietnamLocations';

export interface RoommateFilterValues {
  keyword: string;
  provinceId?: number;
  wardId?: number;
  minPrice?: number;
  maxPrice?: number;
  roomFilter: 'ALL' | 'HAS_ROOM' | 'NO_ROOM';
  gender: 'ALL' | 'MALE_ONLY' | 'FEMALE_ONLY';
  noSmokingOnly: boolean;
  petFriendlyOnly: boolean;
  mapArea: SearchAreaValue | null;
}

export interface RoommateFilterSidebarProps {
  values: RoommateFilterValues;
  onChange: (newValues: Partial<RoommateFilterValues>) => void;
  onReset: () => void;
  onOpenMapModal: () => void;
}

const ROOM_FILTER_OPTIONS: { value: RoommateFilterValues['roomFilter']; label: string }[] = [
  { value: 'ALL', label: 'Tất cả' },
  { value: 'HAS_ROOM', label: 'Đã có phòng' },
  { value: 'NO_ROOM', label: 'Chưa có phòng' },
];

const GENDER_OPTIONS: { value: RoommateFilterValues['gender']; label: string }[] = [
  { value: 'ALL', label: 'Tất cả' },
  { value: 'MALE_ONLY', label: 'Nam' },
  { value: 'FEMALE_ONLY', label: 'Nữ' },
];

export const RoommateFilterSidebar: React.FC<RoommateFilterSidebarProps> = ({
  values,
  onChange,
  onReset,
  onOpenMapModal,
}) => {
  const provinces = useMemo(() => getProvinces(), []);
  const availableWards = useMemo(
    () => (values.provinceId ? getWardsByProvinceId(values.provinceId) : []),
    [values.provinceId]
  );

  const activeFilterCount = useMemo(() => {
    let count = 0;
    if (values.keyword.trim()) count++;
    if (values.provinceId) count++;
    if (values.wardId) count++;
    if (values.minPrice !== undefined || values.maxPrice !== undefined) count++;
    if (values.roomFilter !== 'ALL') count++;
    if (values.gender !== 'ALL') count++;
    if (values.noSmokingOnly) count++;
    if (values.petFriendlyOnly) count++;
    if (values.mapArea) count++;
    return count;
  }, [values]);

  const hasMapArea = Boolean(values.mapArea?.latitude && values.mapArea?.longitude);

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
          placeholder="Tiêu đề, khu vực, người đăng..."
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
            onClick={onOpenMapModal}
            className={`flex-1 h-9 px-3 rounded-lg border text-[13px] font-medium flex items-center justify-center gap-1.5 transition-colors cursor-pointer ${hasMapArea
                ? 'border-stay-primary/40 bg-stay-primary-subtle text-stay-primary'
                : 'border-stay-border bg-stay-bg-app text-stay-text hover:border-stay-primary/50'
              }`}
          >
            <MapPin className="w-3.5 h-3.5 shrink-0" />
            <span className="truncate">
              {hasMapArea
                ? `Bán kính ${values.mapArea?.radiusKm || 3} km`
                : 'Chọn trên bản đồ'}
            </span>
          </button>
          {hasMapArea && (
            <button
              type="button"
              onClick={() => onChange({ mapArea: null })}
              title="Xóa vùng đã chọn"
              className="h-9 w-9 shrink-0 rounded-lg border border-stay-border text-stay-text-secondary hover:text-rose-600 hover:border-rose-300 flex items-center justify-center transition-colors cursor-pointer"
            >
              <X className="w-3.5 h-3.5" />
            </button>
          )}
        </div>
      </div>

      {/* Giá chia sẻ */}
      <div className="p-4 space-y-2">
        <label className="block text-xs font-medium text-stay-text-secondary">
          Giá chia sẻ (VNĐ / người / tháng)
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

      {/* Loại bài đăng */}
      <div className="p-4 space-y-2">
        <label className="block text-xs font-medium text-stay-text-secondary">
          Loại bài đăng
        </label>
        <div className="grid grid-cols-3 gap-1 p-1 bg-stay-bg-app rounded-lg border border-stay-border">
          {ROOM_FILTER_OPTIONS.map((item) => {
            const isSelected = values.roomFilter === item.value;
            return (
              <button
                key={item.value}
                type="button"
                onClick={() => onChange({ roomFilter: item.value })}
                className={`text-xs py-1.5 px-1 rounded-md font-medium transition cursor-pointer text-center truncate ${isSelected
                    ? 'bg-stay-primary text-white shadow-xs'
                    : 'text-stay-text-secondary hover:text-stay-text'
                  }`}
              >
                {item.label}
              </button>
            );
          })}
        </div>
      </div>

      {/* Ưu tiên giới tính */}
      <div className="p-4 space-y-2">
        <label className="block text-xs font-medium text-stay-text-secondary">
          Ưu tiên giới tính
        </label>
        <div className="grid grid-cols-3 gap-1 p-1 bg-stay-bg-app rounded-lg border border-stay-border">
          {GENDER_OPTIONS.map((item) => {
            const isSelected = values.gender === item.value;
            return (
              <button
                key={item.value}
                type="button"
                onClick={() => onChange({ gender: item.value })}
                className={`text-xs py-1.5 px-1 rounded-md font-medium transition cursor-pointer text-center truncate ${isSelected
                    ? 'bg-stay-primary text-white shadow-xs'
                    : 'text-stay-text-secondary hover:text-stay-text'
                  }`}
              >
                {item.label}
              </button>
            );
          })}
        </div>
      </div>

      {/* Tiêu chí sinh hoạt */}
      <div className="p-4 space-y-2.5">
        <label className="block text-xs font-medium text-stay-text-secondary">
          Tiêu chí sinh hoạt
        </label>
        <div className="grid grid-cols-2 gap-x-2.5 gap-y-2">
          <Checkbox
            checked={values.noSmokingOnly}
            onChange={(e) => onChange({ noSmokingOnly: e.target.checked })}
            className="text-[13px] text-stay-text !m-0 leading-tight"
          >
            Không hút thuốc
          </Checkbox>
          <Checkbox
            checked={values.petFriendlyOnly}
            onChange={(e) => onChange({ petFriendlyOnly: e.target.checked })}
            className="text-[13px] text-stay-text !m-0 leading-tight"
          >
            Cho phép thú cưng
          </Checkbox>
        </div>
      </div>
    </aside>
  );
};
