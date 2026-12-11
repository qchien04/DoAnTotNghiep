import React, { useMemo } from 'react';
import { Form, Input, Select, Button, FormInstance } from 'antd';
import { Home, Building2, Compass, MapPin, RotateCcw, ImagePlus, X } from 'lucide-react';
import { Room } from '@/shared/types/landlord';
import { TenantContractResponse } from '@/shared/types/tenant';
import { RoomLocationSection, SearchAreaValue } from '@/shared/components';
import {
  getProvinces,
  getWardsByProvinceId,
  getProvinceName,
  getWardName,
} from '@/shared/constants/vietnamLocations';
import { removeAccents } from '@/shared/utils/locationGeocode';
import { PostSource, formatMoney } from '../utils/postFormUtils';

export interface MyContractRoomSummary {
  contractId: string | number;
  id: string;
  name: string;
  buildingName: string;
  address: string;
  monthlyRent?: number;
}

interface PostSourceSectionProps {
  form: FormInstance;
  postSource: PostSource;
  onSelectSource: (next: PostSource) => void;
  activeContracts: TenantContractResponse[];
  selectedContractId?: string | number | null;
  onChangeContract: (contractId: string | number) => void;
  myRoom: MyContractRoomSummary | null;
  selectedPlatformRoom: Room | null;
  onOpenPlatformModal: () => void;
  uploadedImages: string[];
  isUploadingImages: boolean;
  fileInputRef: React.RefObject<HTMLInputElement | null>;
  onUploadFiles: (e: React.ChangeEvent<HTMLInputElement>) => void;
  onRemoveImage: (index: number) => void;
  noRoomProvinceId: number;
  onNoRoomProvinceChange: (provId: number) => void;
  onNoRoomWardChange: (wardId?: number) => void;
  hasPickedFromMap: boolean;
  mapArea: SearchAreaValue;
  onOpenMapModal: () => void;
}

export const PostSourceSection: React.FC<PostSourceSectionProps> = ({
  form,
  postSource,
  onSelectSource,
  activeContracts,
  selectedContractId,
  onChangeContract,
  myRoom,
  selectedPlatformRoom,
  onOpenPlatformModal,
  uploadedImages,
  isUploadingImages,
  fileInputRef,
  onUploadFiles,
  onRemoveImage,
  noRoomProvinceId,
  onNoRoomProvinceChange,
  onNoRoomWardChange,
  hasPickedFromMap,
  mapArea,
  onOpenMapModal,
}) => {
  const provinces = useMemo(() => getProvinces(), []);
  const noRoomWards = useMemo(
    () => getWardsByProvinceId(noRoomProvinceId),
    [noRoomProvinceId]
  );
  const noRoomWardId: number | undefined = Form.useWatch('noRoomWardId', form);

  const sourceOptions: { key: PostSource; label: string; disabled?: boolean }[] = [
    { key: 'MY_ROOM', label: 'Phòng đang thuê', disabled: !myRoom },
    { key: 'PLATFORM_ROOM', label: 'Phòng trên sàn' },
    { key: 'UNLISTED_ROOM', label: 'Phòng ngoài sàn' },
    { key: 'NO_ROOM', label: 'Chưa có phòng' },
  ];

  const pickedAreaLabel = [
    noRoomWardId ? getWardName(noRoomWardId) : '',
    getProvinceName(noRoomProvinceId),
  ]
    .filter(Boolean)
    .join(', ');

  return (
    <section className="rounded-xl border border-stay-border bg-stay-card-bg p-4 sm:p-5 space-y-4">
      <h3 className="text-[15px] font-semibold text-stay-text">Nguồn phòng &amp; khu vực</h3>

      <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
        {sourceOptions.map((opt) => {
          const isActive = postSource === opt.key;
          return (
            <button
              key={opt.key}
              type="button"
              disabled={opt.disabled}
              onClick={() => onSelectSource(opt.key)}
              className={`h-10 px-3 rounded-lg border text-[14px] font-medium transition-colors ${
                opt.disabled
                  ? 'opacity-45 cursor-not-allowed border-stay-border text-stay-text-muted bg-stay-card-bg'
                  : isActive
                    ? 'border-stay-primary text-stay-primary bg-stay-card-bg cursor-pointer'
                    : 'border-stay-border text-stay-text-secondary bg-stay-card-bg hover:border-stay-primary/50 hover:text-stay-text cursor-pointer'
              }`}
            >
              {opt.label}
            </button>
          );
        })}
      </div>

      {postSource === 'MY_ROOM' && myRoom && (
        <div className="pt-4 border-t border-stay-border-subtle space-y-3">
          {activeContracts.length > 1 && (
            <div className="flex flex-wrap items-center justify-between gap-3 pb-3 border-b border-stay-border-subtle">
              <span className="text-[14px] font-medium text-stay-text">Chọn phòng đang thuê</span>
              <Select
                value={selectedContractId}
                onChange={onChangeContract}
                className="w-64"
                options={activeContracts.map((c) => ({
                  value: c.id,
                  label: `${c.room?.name || 'Phòng'}${c.room?.buildingName ? ` (${c.room.buildingName})` : ''}`,
                }))}
              />
            </div>
          )}
          <div className="flex items-start justify-between gap-4">
            <div className="flex items-start gap-2.5 min-w-0">
              <Home className="w-4 h-4 text-stay-primary shrink-0 mt-1" />
              <div className="min-w-0">
                <div className="text-[14px] font-medium text-stay-text">
                  {myRoom.name}
                  {myRoom.buildingName ? ` — ${myRoom.buildingName}` : ''}
                </div>
                <div className="text-[13px] text-stay-text-secondary mt-0.5">
                  {myRoom.address || 'Chưa cập nhật địa chỉ'}
                </div>
              </div>
            </div>
            <div className="text-[14px] font-semibold text-stay-text shrink-0 tabular-nums">
              {myRoom.monthlyRent ? formatMoney(myRoom.monthlyRent) : '—'}
            </div>
          </div>
        </div>
      )}

      {postSource === 'PLATFORM_ROOM' && (
        <div className="pt-4 border-t border-stay-border-subtle">
          {selectedPlatformRoom ? (
            <div className="flex items-start gap-3">
              {selectedPlatformRoom.coverImageUrl ? (
                <img
                  src={selectedPlatformRoom.coverImageUrl}
                  alt={selectedPlatformRoom.name}
                  className="w-16 h-16 rounded-lg object-cover border border-stay-border shrink-0"
                />
              ) : (
                <Building2 className="w-5 h-5 text-stay-primary shrink-0 mt-1" />
              )}
              <div className="min-w-0 flex-1 space-y-1">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-[14px] font-medium text-stay-text truncate">
                    {selectedPlatformRoom.name}
                    {selectedPlatformRoom.buildingName ? ` — ${selectedPlatformRoom.buildingName}` : ''}
                  </span>
                  <Button
                    size="small"
                    icon={<RotateCcw className="w-3.5 h-3.5" />}
                    onClick={onOpenPlatformModal}
                  >
                    Đổi phòng
                  </Button>
                </div>
                <div className="flex flex-wrap items-center justify-between gap-2 text-[13px]">
                  <span className="text-stay-text-secondary flex items-center gap-1 truncate">
                    <MapPin className="w-3.5 h-3.5 shrink-0" />
                    {selectedPlatformRoom.addressDetail || 'Chưa rõ địa chỉ'}
                  </span>
                  <span className="text-[14px] font-semibold text-stay-text tabular-nums shrink-0">
                    {selectedPlatformRoom.listedPrice
                      ? `${formatMoney(selectedPlatformRoom.listedPrice)}/tháng`
                      : '—'}
                  </span>
                </div>
              </div>
            </div>
          ) : (
            <button
              type="button"
              onClick={onOpenPlatformModal}
              className="w-full rounded-lg border border-dashed border-stay-border p-5 text-[14px] font-medium text-stay-text-secondary hover:border-stay-primary hover:text-stay-primary transition-colors cursor-pointer"
            >
              + Chọn phòng trọ đang có trên sàn Roomi
            </button>
          )}
        </div>
      )}

      {postSource === 'UNLISTED_ROOM' && (
        <div className="pt-4 border-t border-stay-border-subtle space-y-4">
          <RoomLocationSection
            form={form}
            initialLat={21.0285}
            initialLng={105.8048}
            initialProvinceId={1}
            mapHeight="240px"
          />

          <div className="space-y-2.5">
            <div className="flex items-center justify-between gap-2">
              <span className="text-[14px] font-medium text-stay-text">
                Ảnh phòng trọ ({uploadedImages.length}/8)
              </span>
              <input
                ref={fileInputRef}
                type="file"
                multiple
                accept="image/*"
                style={{ display: 'none' }}
                onChange={onUploadFiles}
              />
              <Button
                size="small"
                icon={<ImagePlus className="w-3.5 h-3.5" />}
                loading={isUploadingImages}
                disabled={uploadedImages.length >= 8}
                onClick={() => fileInputRef.current?.click()}
              >
                Tải ảnh lên
              </Button>
            </div>

            {uploadedImages.length > 0 ? (
              <div className="grid grid-cols-4 sm:grid-cols-6 gap-2.5">
                {uploadedImages.map((url, idx) => (
                  <div
                    key={`${url}-${idx}`}
                    className="relative rounded-lg overflow-hidden border border-stay-border aspect-square"
                  >
                    <img src={url} alt={`Ảnh ${idx + 1}`} className="w-full h-full object-cover" />
                    {idx === 0 && (
                      <span className="absolute top-1 left-1 bg-stay-primary text-white text-[10px] font-medium px-1.5 py-0.5 rounded">
                        Ảnh bìa
                      </span>
                    )}
                    <button
                      type="button"
                      onClick={() => onRemoveImage(idx)}
                      className="absolute top-1 right-1 w-5 h-5 rounded-full bg-black/65 hover:bg-black text-white flex items-center justify-center cursor-pointer"
                      title="Xóa ảnh"
                    >
                      <X className="w-3 h-3" />
                    </button>
                  </div>
                ))}
              </div>
            ) : (
              <div
                onClick={() => fileInputRef.current?.click()}
                className="border border-dashed border-stay-border rounded-lg p-5 text-center cursor-pointer hover:border-stay-primary transition-colors text-[13px] text-stay-text-secondary"
              >
                Bấm vào đây để chọn ảnh phòng (tối thiểu 1 ảnh, tối đa 8 ảnh)
              </div>
            )}
          </div>
        </div>
      )}

      {postSource === 'NO_ROOM' && (
        <div className="pt-4 border-t border-stay-border-subtle space-y-3.5">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <Form.Item
              label={<span className="text-[14px] font-medium text-stay-text">Tỉnh / Thành phố</span>}
              name="noRoomProvinceId"
              rules={[{ required: true, message: 'Vui lòng chọn Tỉnh / Thành phố' }]}
              className="mb-0"
            >
              <Select
                size="large"
                showSearch
                optionFilterProp="label"
                filterOption={(input, option) =>
                  removeAccents(String(option?.label ?? '')).includes(removeAccents(input))
                }
                options={provinces.map((p) => ({ value: p.id, label: p.name }))}
                onChange={onNoRoomProvinceChange}
              />
            </Form.Item>

            <Form.Item
              label={<span className="text-[14px] font-medium text-stay-text">Phường / Xã</span>}
              name="noRoomWardId"
              className="mb-0"
            >
              <Select
                size="large"
                showSearch
                allowClear
                placeholder="Chọn Phường / Xã (tùy chọn)"
                optionFilterProp="label"
                filterOption={(input, option) =>
                  removeAccents(String(option?.label ?? '')).includes(removeAccents(input))
                }
                options={noRoomWards.map((w) => ({ value: w.id, label: w.name }))}
                onChange={onNoRoomWardChange}
              />
            </Form.Item>
          </div>

          <Form.Item
            label={<span className="text-[14px] font-medium text-stay-text">Khu vực mong muốn</span>}
            name="roomAddress"
            rules={[{ required: true, message: 'Vui lòng nhập khu vực mong muốn' }]}
            className="mb-0"
          >
            <Input size="large" placeholder="VD: Gần ĐH Quốc Gia, khu vực Mỹ Đình, đường Xuân Thủy..." />
          </Form.Item>

          <button
            type="button"
            onClick={onOpenMapModal}
            className={`w-full py-2.5 px-3 rounded-lg border flex items-center justify-between text-[13px] transition-colors cursor-pointer ${
              hasPickedFromMap
                ? 'border-stay-primary text-stay-primary'
                : 'border-dashed border-stay-border text-stay-text-secondary hover:border-stay-primary hover:text-stay-primary'
            }`}
          >
            <span className="flex items-center gap-2 truncate">
              <Compass className="w-4 h-4 shrink-0" />
              <span className="truncate">
                {hasPickedFromMap
                  ? `Đã khoanh vùng: ${pickedAreaLabel} (${mapArea.radiusKm} km)`
                  : 'Khoanh vùng khu vực tìm kiếm trên bản đồ'}
              </span>
            </span>
            <span className="font-medium shrink-0 pl-2">
              {hasPickedFromMap ? 'Đổi vị trí' : 'Mở bản đồ'}
            </span>
          </button>
        </div>
      )}
    </section>
  );
};
