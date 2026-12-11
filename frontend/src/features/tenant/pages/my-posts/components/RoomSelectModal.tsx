import React, { useState, useMemo } from 'react';
import { Modal, Input, Select, Button, Spin, Empty, Pagination } from 'antd';
import { Search, Home, MapPin, Check, Sparkles } from 'lucide-react';
import { usePublicRooms } from '@/shared/hooks';
import { Room } from '@/shared/types/landlord';
import { getProvinces, getWardsByProvinceId } from '@/shared/constants/vietnamLocations';
import { removeAccents } from '@/shared/utils/locationGeocode';

interface RoomSelectModalProps {
  open: boolean;
  onCancel: () => void;
  onSelect: (room: Room) => void;
  selectedRoomId?: number | string | null;
}

const PAGE_SIZE = 6;
const DEFAULT_COVER =
  'https://images.unsplash.com/photo-1522708323590-d24dbb6b0267?w=600&auto=format&fit=crop&q=80';

export const RoomSelectModal: React.FC<RoomSelectModalProps> = ({
  open,
  onCancel,
  onSelect,
  selectedRoomId,
}) => {
  const [keyword, setKeyword] = useState('');
  const [appliedKeyword, setAppliedKeyword] = useState('');
  const [provinceId, setProvinceId] = useState<number | undefined>(undefined);
  const [wardId, setWardId] = useState<number | undefined>(undefined);
  const [page, setPage] = useState(0);

  const provinces = useMemo(() => getProvinces(), []);
  const wards = useMemo(
    () => (provinceId ? getWardsByProvinceId(provinceId) : []),
    [provinceId]
  );

  const { pageInfo, isLoading } = usePublicRooms(
    {
      keyword: appliedKeyword || undefined,
      provinceId,
      wardId,
      page,
      size: PAGE_SIZE,
    },
    open
  );

  const rooms = pageInfo?.items ?? [];
  const totalElements = pageInfo?.totalElements ?? 0;

  const handleSearch = () => {
    setPage(0);
    setAppliedKeyword(keyword.trim());
  };

  return (
    <Modal
      title={
        <div className="flex items-center gap-2 text-base font-semibold text-stay-text pb-2 border-b border-stay-border">
          <Home className="w-4 h-4 text-stay-primary" />
          <span>Chọn phòng trọ có sẵn trên nền tảng Roomi</span>
        </div>
      }
      open={open}
      onCancel={onCancel}
      footer={null}
      width={860}
      centered
      destroyOnClose
    >
      <div className="pt-3 space-y-4">
        <div className="flex flex-wrap items-center gap-2.5">
          <div className="flex-1 min-w-[200px]">
            <Input
              prefix={<Search className="w-4 h-4 text-stay-text-muted mr-1" />}
              placeholder="Tìm theo tên phòng, tòa nhà, địa chỉ..."
              value={keyword}
              onChange={(e) => setKeyword(e.target.value)}
              onPressEnter={handleSearch}
              allowClear
              className="h-10"
            />
          </div>

          <Select
            showSearch
            allowClear
            placeholder="Tỉnh / Thành phố"
            optionFilterProp="label"
            filterOption={(input, option) =>
              removeAccents(String(option?.label ?? '')).includes(removeAccents(input))
            }
            options={provinces.map((p) => ({ value: p.id, label: p.name }))}
            value={provinceId}
            onChange={(val) => {
              setProvinceId(val);
              setWardId(undefined);
              setPage(0);
            }}
            className="w-44 h-10"
          />

          <Select
            showSearch
            allowClear
            disabled={!provinceId}
            placeholder="Phường / Xã"
            optionFilterProp="label"
            filterOption={(input, option) =>
              removeAccents(String(option?.label ?? '')).includes(removeAccents(input))
            }
            options={wards.map((w) => ({ value: w.id, label: w.name }))}
            value={wardId}
            onChange={(val) => {
              setWardId(val);
              setPage(0);
            }}
            className="w-44 h-10"
          />

          <Button
            type="primary"
            onClick={handleSearch}
            className="h-10 bg-stay-primary hover:bg-stay-primary-hover px-4"
          >
            Tìm kiếm
          </Button>
        </div>

        <div className="min-h-[360px] max-h-[55vh] overflow-y-auto pr-1">
          {isLoading ? (
            <div className="flex flex-col items-center justify-center py-20 space-y-3">
              <Spin size="large" />
              <span className="text-xs text-stay-text-secondary">Đang tải danh sách phòng...</span>
            </div>
          ) : rooms.length === 0 ? (
            <div className="py-16">
              <Empty description="Không tìm thấy phòng trọ phù hợp trên sàn" />
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 gap-3.5">
              {rooms.map((room) => {
                const isSelected = Boolean(selectedRoomId && String(selectedRoomId) === String(room.id));
                const coverImage = room.coverImageUrl || room.imageUrls?.[0] || DEFAULT_COVER;
                const serviceCount = room.services?.length || 0;

                return (
                  <div
                    key={room.id}
                    className={`rounded-xl border p-3.5 flex flex-col justify-between transition-all duration-200 ${
                      isSelected
                        ? 'border-stay-primary bg-stay-primary-subtle ring-2 ring-stay-primary/30'
                        : 'border-stay-border bg-stay-card-bg hover:border-stay-primary/50'
                    }`}
                  >
                    <div className="space-y-2.5">
                      <div className="flex gap-3">
                        <img
                          src={coverImage}
                          alt={room.name}
                          className="w-20 h-20 rounded-lg object-cover border border-stay-border shrink-0"
                        />
                        <div className="flex-1 min-w-0">
                          <div className="flex items-start justify-between gap-1.5">
                            <h4 className="font-semibold text-stay-text text-sm truncate m-0">
                              {room.name}
                            </h4>
                            {isSelected && (
                              <span className="px-2 py-0.5 rounded-full text-[10px] font-semibold bg-stay-primary text-white shrink-0">
                                Đang chọn
                              </span>
                            )}
                          </div>
                          {room.buildingName && (
                            <p className="text-xs text-stay-text-secondary truncate mt-0.5 mb-0">
                              {room.buildingName}
                            </p>
                          )}
                          <p className="text-xs text-stay-text-muted truncate flex items-center gap-1 mt-1 mb-0">
                            <MapPin className="w-3 h-3 shrink-0 text-stay-primary" />
                            <span>{room.addressDetail || 'Chưa cập nhật địa chỉ'}</span>
                          </p>
                        </div>
                      </div>

                      <div className="flex items-center justify-between pt-2 border-t border-stay-border-subtle text-xs">
                        <div>
                          <span className="text-stay-text-muted block">Giá phòng</span>
                          <span className="font-semibold text-stay-primary text-sm">
                            {Number(room.listedPrice || 0).toLocaleString()} đ
                          </span>
                        </div>

                        <div className="text-right">
                          <span className="text-stay-text-muted block">Diện tích / Sức chứa</span>
                          <span className="font-medium text-stay-text">
                            {room.area}m² • {room.maxCapacity || 2} người
                          </span>
                        </div>
                      </div>

                      {serviceCount > 0 && (
                        <div className="pt-1.5 flex flex-wrap gap-1">
                          {room.services?.slice(0, 3).map((srv, idx) => (
                            <span
                              key={idx}
                              className="text-xs px-1.5 py-0.5 rounded bg-stay-bg-app border border-stay-border text-stay-text-secondary"
                            >
                              {srv.name}: {Number(srv.unitPrice || 0).toLocaleString()}đ/{srv.unit || 'tháng'}
                            </span>
                          ))}
                          {serviceCount > 3 && (
                            <span className="text-xs px-1.5 py-0.5 rounded bg-stay-bg-app border border-stay-border text-stay-text-muted">
                              +{serviceCount - 3} dịch vụ khác
                            </span>
                          )}
                        </div>
                      )}
                    </div>

                    <div className="pt-3 mt-2 border-t border-stay-border-subtle flex justify-end">
                      <Button
                        type={isSelected ? 'default' : 'primary'}
                        size="small"
                        icon={
                          isSelected ? (
                            <Check className="w-3.5 h-3.5 text-stay-primary" />
                          ) : (
                            <Sparkles className="w-3.5 h-3.5" />
                          )
                        }
                        onClick={() => {
                          onSelect(room);
                          onCancel();
                        }}
                        className={`rounded-lg text-xs font-semibold ${
                          isSelected
                            ? 'border-stay-primary text-stay-primary'
                            : 'bg-stay-primary hover:bg-stay-primary-hover'
                        }`}
                      >
                        {isSelected ? 'Đã chọn phòng này' : 'Chọn phòng này'}
                      </Button>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>

        {totalElements > PAGE_SIZE && (
          <div className="flex justify-end pt-2 border-t border-stay-border">
            <Pagination
              current={page + 1}
              pageSize={PAGE_SIZE}
              total={totalElements}
              onChange={(p) => setPage(p - 1)}
              showSizeChanger={false}
              size="small"
            />
          </div>
        )}
      </div>
    </Modal>
  );
};
