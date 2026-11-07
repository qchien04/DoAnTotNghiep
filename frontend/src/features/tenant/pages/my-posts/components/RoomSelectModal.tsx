import React, { useState, useEffect } from 'react';
import { Modal, Input, Select, Button, Spin, Empty, Pagination, Tag } from 'antd';
import { Search, Home, MapPin, Check, Sparkles } from 'lucide-react';
import { publicRoomService, PublicRoomSearchRequest } from '@/features/room/services/publicRoomService';
import { Room } from '@/shared/types/landlord';

interface RoomSelectModalProps {
  open: boolean;
  onCancel: () => void;
  onSelect: (room: Room) => void;
  selectedRoomId?: number | string | null;
}

const DISTRICT_OPTIONS = [
  { value: '', label: 'Tất cả quận/huyện' },
  { value: 'Cầu Giấy', label: 'Quận Cầu Giấy' },
  { value: 'Đống Đa', label: 'Quận Đống Đa' },
  { value: 'Hai Bà Trưng', label: 'Quận Hai Bà Trưng' },
  { value: 'Thanh Xuân', label: 'Quận Thanh Xuân' },
  { value: 'Nam Từ Liêm', label: 'Quận Nam Từ Liêm' },
  { value: 'Ba Đình', label: 'Quận Ba Đình' },
  { value: 'Bắc Từ Liêm', label: 'Quận Bắc Từ Liêm' },
  { value: 'Tây Hồ', label: 'Quận Tây Hồ' },
  { value: 'Hà Đông', label: 'Quận Hà Đông' },
  { value: 'Hoàng Mai', label: 'Quận Hoàng Mai' },
];

export const RoomSelectModal: React.FC<RoomSelectModalProps> = ({
  open,
  onCancel,
  onSelect,
  selectedRoomId,
}) => {
  const [keyword, setKeyword] = useState('');
  const [district, setDistrict] = useState('');
  const [page, setPage] = useState(0);
  const pageSize = 6;
  const [loading, setLoading] = useState(false);
  const [rooms, setRooms] = useState<Room[]>([]);
  const [totalElements, setTotalElements] = useState(0);

  const fetchRooms = async () => {
    if (!open) return;
    setLoading(true);
    try {
      const req: PublicRoomSearchRequest = {
        keyword: keyword.trim() || undefined,
        district: district || undefined,
        page,
        size: pageSize,
      };
      const res = await publicRoomService.searchRooms(req);
      setRooms(res.items || []);
      setTotalElements(res.totalElements || 0);
    } catch {
      // Ignore error
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (open) {
      fetchRooms();
    }
  }, [open, page, pageSize, district]);

  const handleSearch = () => {
    setPage(0);
    fetchRooms();
  };

  return (
    <Modal
      title={
        <div className="flex items-center gap-2 text-base font-semibold text-stay-text pb-2 border-b border-stay-border">
          <Home className="w-4.5 h-4.5 text-stay-primary" />
          <span>Chọn phòng trọ có sẵn trên nền tảng Roomi</span>
        </div>
      }
      open={open}
      onCancel={onCancel}
      footer={null}
      width={820}
      centered
      destroyOnClose
    >
      <div className="pt-3 space-y-4">
        {/* Bộ lọc tìm kiếm phòng */}
        <div className="flex flex-wrap items-center gap-2.5">
          <div className="flex-1 min-w-[220px]">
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
            options={DISTRICT_OPTIONS}
            value={district}
            onChange={(val) => {
              setDistrict(val);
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

        {/* Danh sách phòng */}
        <div className="min-h-[360px] max-h-[55vh] overflow-y-auto pr-1">
          {loading ? (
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
                const isSelected = selectedRoomId && String(selectedRoomId) === String(room.id);
                const coverImage =
                  room.coverImageUrl ||
                  (room.imageUrls && room.imageUrls[0]) ||
                  'https://images.unsplash.com/photo-1522708323590-d24dbb6b0267?w=600&auto=format&fit=crop&q=80';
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
                      {/* Ảnh & Tên phòng */}
                      <div className="flex gap-3">
                        <img
                          src={coverImage}
                          alt={room.name}
                          className="w-20 h-20 rounded-lg object-cover border border-stay-border shrink-0"
                        />
                        <div className="flex-1 min-w-0">
                          <div className="flex items-start justify-between gap-1">
                            <h4 className="font-bold text-stay-text text-sm truncate">
                              {room.name}
                            </h4>
                            {isSelected && (
                              <Tag color="indigo" className="m-0 text-[11px] font-semibold">
                                Đang chọn
                              </Tag>
                            )}
                          </div>
                          {room.buildingName && (
                            <p className="text-xs text-stay-text-secondary truncate mt-0.5">
                              {room.buildingName}
                            </p>
                          )}
                          <p className="text-[11px] text-stay-text-muted truncate flex items-center gap-1 mt-1">
                            <MapPin className="w-3 h-3 shrink-0 text-stay-primary" />
                            <span>{room.addressDetail || 'Hà Nội'}</span>
                          </p>
                        </div>
                      </div>

                      {/* Chi phí & diện tích */}
                      <div className="flex items-center justify-between pt-2 border-t border-stay-border-subtle text-xs">
                        <div>
                          <span className="text-stay-text-muted block text-[10px]">Giá phòng</span>
                          <span className="font-bold text-stay-primary text-sm">
                            {Number(room.listedPrice || 0).toLocaleString()} đ
                          </span>
                        </div>

                        <div className="text-right">
                          <span className="text-stay-text-muted block text-[10px]">Diện tích / Sức chứa</span>
                          <span className="font-medium text-stay-text">
                            {room.area}m² • {room.maxCapacity || 2} người
                          </span>
                        </div>
                      </div>

                      {/* Dịch vụ tiện ích đính kèm */}
                      {serviceCount > 0 && (
                        <div className="pt-1.5 flex flex-wrap gap-1">
                          {room.services?.slice(0, 3).map((srv: any, idx: number) => (
                            <span
                              key={idx}
                              className="text-[10px] px-1.5 py-0.5 rounded bg-stay-bg-app border border-stay-border text-stay-text-secondary"
                            >
                              {srv.name}: {Number(srv.unitPrice || 0).toLocaleString()}đ/{srv.unit || 'tháng'}
                            </span>
                          ))}
                          {serviceCount > 3 && (
                            <span className="text-[10px] px-1.5 py-0.5 rounded bg-stay-bg-app border border-stay-border text-stay-text-muted">
                              +{serviceCount - 3} dịch vụ khác
                            </span>
                          )}
                        </div>
                      )}
                    </div>

                    {/* Nút hành động */}
                    <div className="pt-3 mt-2 border-t border-stay-border-subtle flex justify-end">
                      <Button
                        type={isSelected ? 'default' : 'primary'}
                        size="small"
                        icon={isSelected ? <Check className="w-3.5 h-3.5 text-stay-primary" /> : <Sparkles className="w-3.5 h-3.5" />}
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

        {/* Phân trang */}
        {totalElements > pageSize && (
          <div className="flex justify-end pt-2 border-t border-stay-border">
            <Pagination
              current={page + 1}
              pageSize={pageSize}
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
