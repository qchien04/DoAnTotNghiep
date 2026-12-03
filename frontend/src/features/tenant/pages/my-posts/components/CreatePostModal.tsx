import React, { useState, useEffect, useRef } from 'react';
import {
  Drawer,
  Modal,
  Form,
  Input,
  InputNumber,
  Select,
  Switch,
  Button,
  Tag,
  message,
} from 'antd';
import { useCreatePost, useTenantContracts, useUploadMultipleImages } from '@/shared/hooks';
import {
  Users,
  ShieldCheck,
  Zap,
  Home,
  Building2,
  Compass,
  MapPin,
  Sparkles,
  RotateCcw,
  Minus,
  Plus,
  UploadCloud,
  ImagePlus,
  X,
} from 'lucide-react';
import { Room } from '@/shared/types/landlord';
import {
  SearchAreaMapPicker,
  SearchAreaValue,
  RoomLocationSection,
} from '@/shared/components';
import { RoomSelectModal } from './RoomSelectModal';
import {
  getProvinceName,
  getWardName,
} from '@/shared/constants/vietnamLocations';

interface CreatePostModalProps {
  open: boolean;
  onCancel: () => void;
  onSuccess: () => void;
}

type PostSource = 'MY_ROOM' | 'PLATFORM_ROOM' | 'UNLISTED_ROOM' | 'NO_ROOM';

const CITY_OPTIONS = [
  { value: 'Hà Nội', label: 'Hà Nội' },
  { value: 'Hồ Chí Minh', label: 'TP. Hồ Chí Minh' },
  { value: 'Đà Nẵng', label: 'Đà Nẵng' },
  { value: 'Hải Phòng', label: 'Hải Phòng' },
  { value: 'Cần Thơ', label: 'Cần Thơ' },
];

const DISTRICT_OPTIONS = [
  { value: 'Cầu Giấy', label: 'Quận Cầu Giấy' },
  { value: 'Đống Đa', label: 'Quận Đống Đa' },
  { value: 'Thanh Xuân', label: 'Quận Thanh Xuân' },
  { value: 'Ba Đình', label: 'Quận Ba Đình' },
  { value: 'Hai Bà Trưng', label: 'Quận Hai Bà Trưng' },
  { value: 'Hoàn Kiếm', label: 'Quận Hoàn Kiếm' },
  { value: 'Nam Từ Liêm', label: 'Quận Nam Từ Liêm' },
  { value: 'Bắc Từ Liêm', label: 'Quận Bắc Từ Liêm' },
  { value: 'Hà Đông', label: 'Quận Hà Đông' },
  { value: 'Hoàng Mai', label: 'Quận Hoàng Mai' },
  { value: 'Long Biên', label: 'Quận Long Biên' },
  { value: 'Tây Hồ', label: 'Quận Tây Hồ' },
];

const DISTRICT_CENTROIDS: Record<string, { lat: number; lng: number }> = {
  'Cầu Giấy': { lat: 21.0366, lng: 105.7828 },
  'Đống Đa': { lat: 21.0182, lng: 105.8268 },
  'Thanh Xuân': { lat: 20.9984, lng: 105.8125 },
  'Ba Đình': { lat: 21.0341, lng: 105.8239 },
  'Hai Bà Trưng': { lat: 21.0069, lng: 105.8524 },
  'Hoàn Kiếm': { lat: 21.0285, lng: 105.8542 },
  'Nam Từ Liêm': { lat: 21.0163, lng: 105.7644 },
  'Bắc Từ Liêm': { lat: 21.0664, lng: 105.7601 },
  'Hà Đông': { lat: 20.9634, lng: 105.7657 },
  'Hoàng Mai': { lat: 20.9754, lng: 105.8528 },
  'Long Biên': { lat: 21.0384, lng: 105.8943 },
  'Tây Hồ': { lat: 21.0628, lng: 105.8251 },
};

const findClosestDistrict = (lat: number, lng: number): string => {
  let closestDistrict = 'Cầu Giấy';
  let minDistance = Infinity;

  for (const [name, coords] of Object.entries(DISTRICT_CENTROIDS)) {
    const dLat = coords.lat - lat;
    const dLng = coords.lng - lng;
    const distSq = dLat * dLat + dLng * dLng;
    if (distSq < minDistance) {
      minDistance = distSq;
      closestDistrict = name;
    }
  }

  return closestDistrict;
};

const extractLocationFromRoom = (room: {
  address?: string;
  addressDetail?: string;
  provinceId?: number;
  latitude?: number;
  longitude?: number;
}) => {
  let city = 'Hà Nội';
  if (room.provinceId) {
    const provName = getProvinceName(room.provinceId);
    if (provName) {
      city = provName.replace(/^(Thành phố|Tỉnh)\s+/i, '');
    }
  }

  let district = 'Cầu Giấy';
  const addr = (room.addressDetail ?? room.address ?? '').toLowerCase();
  const matched = DISTRICT_OPTIONS.find((d) => addr.includes(d.value.toLowerCase()));
  if (matched) district = matched.value;

  if (room.latitude && room.longitude) {
    district = findClosestDistrict(Number(room.latitude), Number(room.longitude));
  }

  return { city, district };
};

const formatMoney = (v: number) => `${Math.round(v).toLocaleString('vi-VN')} đ`;

/** Nhóm chip chọn 1 giá trị, dùng làm control của Form.Item */
const ChipGroup: React.FC<{
  value?: string;
  onChange?: (v: string) => void;
  options: { value: string; label: string }[];
}> = ({ value, onChange, options }) => (
  <div className="flex flex-wrap gap-1.5">
    {options.map((opt) => (
      <button
        key={opt.value}
        type="button"
        onClick={() => onChange?.(opt.value)}
        className={`h-8 px-3 rounded-full text-xs font-medium border transition-all cursor-pointer ${value === opt.value
          ? 'border-stay-primary bg-stay-primary-subtle text-stay-primary'
          : 'border-stay-border bg-stay-card-bg text-stay-text-secondary hover:border-stay-primary/40'
          }`}
      >
        {opt.label}
      </button>
    ))}
  </div>
);

/** Bộ đếm số người, dùng làm control của Form.Item */
const Stepper: React.FC<{ value?: number; onChange?: (v: number) => void; min: number; max: number }> = ({
  value = 1,
  onChange,
  min,
  max,
}) => (
  <div className="inline-flex items-center rounded-lg border border-stay-border bg-stay-bg-app p-0.5">
    <button
      type="button"
      disabled={value <= min}
      onClick={() => onChange?.(Math.max(min, value - 1))}
      className="w-7 h-7 rounded-md flex items-center justify-center text-stay-text-secondary hover:bg-stay-card-bg hover:text-stay-text disabled:opacity-30 disabled:cursor-not-allowed transition-all cursor-pointer"
    >
      <Minus className="w-3.5 h-3.5" />
    </button>
    <span className="w-9 text-center text-xs font-bold text-stay-text">{value}</span>
    <button
      type="button"
      disabled={value >= max}
      onClick={() => onChange?.(Math.min(max, value + 1))}
      className="w-7 h-7 rounded-md flex items-center justify-center text-stay-text-secondary hover:bg-stay-card-bg hover:text-stay-text disabled:opacity-30 disabled:cursor-not-allowed transition-all cursor-pointer"
    >
      <Plus className="w-3.5 h-3.5" />
    </button>
  </div>
);

const SectionTitle: React.FC<{ children: React.ReactNode }> = ({ children }) => (
  <h3 className="text-[11px] font-bold uppercase tracking-wider text-stay-text-muted mb-2 flex items-center gap-1.5">
    {children}
  </h3>
);

const GENDER_OPTIONS = [
  { value: 'ANY', label: 'Tất cả' },
  { value: 'MALE_ONLY', label: 'Nam' },
  { value: 'FEMALE_ONLY', label: 'Nữ' },
];

const SMOKING_OPTIONS = [
  { value: 'YES', label: 'Không hút thuốc' },
  { value: 'NO', label: 'Chấp nhận hút' },
];

const PET_OPTIONS = [
  { value: 'NO', label: 'Không nuôi thú cưng' },
  { value: 'YES', label: 'Được nuôi thú cưng' },
];

const QUICK_TAGS = ['Sinh viên', 'Đi làm', 'Yên tĩnh', 'Sạch sẽ', 'Giờ giấc tự do', 'Không chung chủ'];

export const CreatePostModal: React.FC<CreatePostModalProps> = ({ open, onCancel, onSuccess }) => {
  const [form] = Form.useForm();
  const { createPost, isCreating: isPending } = useCreatePost();
  const { pageInfo: activeContractsPage } = useTenantContracts({ status: 'ACTIVE' });
  const activeContract = activeContractsPage?.items?.[0];
  const myRoom = activeContract
    ? {
        id: String(activeContract.room?.id || activeContract.id),
        name: activeContract.room?.name || 'Phòng thuê',
        buildingName: activeContract.room?.buildingName || '',
        address: activeContract.room?.fullAddress || '',
        monthlyRent: activeContract.rentPrice,
      }
    : null;

  const [postSource, setPostSource] = useState<PostSource>('MY_ROOM');
  const [selectedPlatformRoom, setSelectedPlatformRoom] = useState<Room | null>(null);
  const [platformModalOpen, setPlatformModalOpen] = useState(false);

  const [hasPickedFromMap, setHasPickedFromMap] = useState(false);
  const [mapArea, setMapArea] = useState<SearchAreaValue>({ latitude: 21.0366, longitude: 105.7828, radiusKm: 3 });
  const [mapModalOpen, setMapModalOpen] = useState(false);
  const [tempMapArea, setTempMapArea] = useState<SearchAreaValue>(mapArea);

  // Quản lý ảnh upload cho phòng ngoài sàn
  const [uploadedImages, setUploadedImages] = useState<string[]>([]);
  const { uploadMultipleImages, isUploading: isUploadingImages } = useUploadMultipleImages();
  const fileInputRef = useRef<HTMLInputElement>(null);

  const neededRoommates: number = Form.useWatch('neededRoommates', form) ?? 1;
  const budget: number | undefined = Form.useWatch('budget', form);
  const district: string | undefined = Form.useWatch('district', form);

  // Giá phòng: có phòng -> lấy cố định; chưa có phòng hoặc ngoài sàn -> nhập tiền phòng
  const roomPrice: number | undefined =
    postSource === 'MY_ROOM'
      ? myRoom?.monthlyRent
      : postSource === 'PLATFORM_ROOM'
        ? selectedPlatformRoom?.listedPrice
        : budget;
  const sharePrice = roomPrice ? Math.round(roomPrice / (neededRoommates + 1)) : undefined;

  const applyLocation = (loc: { city: string; district: string }) => form.setFieldsValue(loc);

  useEffect(() => {
    if (!open) return;
    if (myRoom) {
      setPostSource('MY_ROOM');
      applyLocation(extractLocationFromRoom(myRoom));
    } else {
      setPostSource('NO_ROOM');
      applyLocation({ city: 'Hà Nội', district: 'Cầu Giấy' });
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open, myRoom]);

  const selectMyRoom = () => {
    if (!myRoom) return;
    setPostSource('MY_ROOM');
    applyLocation(extractLocationFromRoom(myRoom));
  };

  const selectPlatformSource = () => {
    setPostSource('PLATFORM_ROOM');
    if (selectedPlatformRoom) {
      applyLocation(extractLocationFromRoom(selectedPlatformRoom));
    } else {
      setPlatformModalOpen(true);
    }
  };

  const handlePickPlatformRoom = (room: Room) => {
    setSelectedPlatformRoom(room);
    setPostSource('PLATFORM_ROOM');
    applyLocation(extractLocationFromRoom(room));
  };

  const selectUnlistedRoom = () => {
    setPostSource('UNLISTED_ROOM');
    if (!form.getFieldValue('provinceId')) {
      form.setFieldsValue({ provinceId: 1, province: 'Thành phố Hà Nội' });
    }
  };

  const selectNoRoom = () => {
    setPostSource('NO_ROOM');
    if (!form.getFieldValue('city')) {
      form.setFieldsValue({ city: 'Hà Nội' });
    }
    if (!form.getFieldValue('district')) {
      form.setFieldsValue({ district: 'Cầu Giấy' });
    }
  };

  const handleUploadFiles = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const files = Array.from(e.target.files || []);
    if (files.length === 0) return;
    try {
      const res = await uploadMultipleImages(files, 'roommate-posts');
      const urls = (res || []).map((r: any) => (typeof r === 'string' ? r : (r?.url || r?.fileUrl))).filter(Boolean);
      if (urls.length > 0) {
        setUploadedImages((prev) => [...prev, ...urls]);
        message.success(`Đã tải lên ${urls.length} ảnh phòng thành công`);
      } else {
        message.warning('Không nhận được ảnh hợp lệ từ máy chủ.');
      }
    } catch {
      // lỗi đã hiển thị trong hook
    } finally {
      if (fileInputRef.current) fileInputRef.current.value = '';
    }
  };

  const handleRemoveImage = (index: number) => {
    setUploadedImages((prev) => prev.filter((_, i) => i !== index));
  };

  const openMapModal = () => {
    setTempMapArea(mapArea);
    setMapModalOpen(true);
  };

  const confirmMapArea = () => {
    setMapArea(tempMapArea);
    setHasPickedFromMap(true);
    const closest = findClosestDistrict(tempMapArea.latitude, tempMapArea.longitude);
    form.setFieldsValue({
      city: 'Hà Nội',
      district: closest,
      roomAddress: `Khu vực quanh ${closest} (Bán kính ${tempMapArea.radiusKm} km)`,
    });
    setMapModalOpen(false);
  };

  const handleOk = async () => {
    try {
      await form.validateFields();
    } catch {
      return; // lỗi hiển thị inline
    }

    if (postSource === 'PLATFORM_ROOM' && !selectedPlatformRoom) {
      message.warning('Vui lòng chọn một phòng trọ trên sàn Roomi.');
      return;
    }
    if (postSource === 'UNLISTED_ROOM' && uploadedImages.length === 0) {
      message.warning('Vui lòng tải lên ít nhất 1 ảnh phòng để người tìm ở ghép tham khảo.');
      return;
    }
    if (!sharePrice) {
      message.warning('Không xác định được giá phòng để chia chi phí.');
      return;
    }

    const values = form.getFieldsValue(true);
    const isUnlisted = postSource === 'UNLISTED_ROOM';
    const isNoRoom = postSource === 'NO_ROOM';
    const rawRoomId =
      postSource === 'MY_ROOM' ? myRoom!.id : postSource === 'PLATFORM_ROOM' ? selectedPlatformRoom!.id : null;
    const roomId = rawRoomId != null ? Number(rawRoomId) : null;

    let finalCity = values.city || 'Hà Nội';
    let finalDistrict = values.district || '';
    let finalAddress: string | undefined = isNoRoom ? values.roomAddress : undefined;

    if (isUnlisted) {
      finalCity = getProvinceName(values.provinceId) || 'Hà Nội';
      finalDistrict = getWardName(values.wardId) || '';
      finalAddress = values.addressDetail;
    }

    await createPost({
      title: values.title,
      description: values.description,
      postType: isNoRoom ? 'SEARCHING_ROOM' : 'HAS_ROOM',
      roomId,
      roomAddress: finalAddress,
      totalRoomPrice: (isNoRoom || isUnlisted) ? values.budget : undefined,
      district: finalDistrict,
      city: finalCity,
      sharePrice,
      imageUrls: isUnlisted ? uploadedImages : undefined,
      neededRoommates: values.neededRoommates,
      genderPreference: values.genderPreference,
      isNoSmoking: values.isNoSmoking === 'YES',
      isPetFriendly: values.isPetFriendly === 'YES',
      isAutoApprove: Boolean(values.isAutoApprove),
      latitude: isUnlisted ? values.latitude : isNoRoom && hasPickedFromMap ? mapArea.latitude : undefined,
      longitude: isUnlisted ? values.longitude : isNoRoom && hasPickedFromMap ? mapArea.longitude : undefined,
      radiusKm: isNoRoom && hasPickedFromMap ? mapArea.radiusKm : undefined,
    });

    form.resetFields();
    setSelectedPlatformRoom(null);
    setHasPickedFromMap(false);
    setUploadedImages([]);
    onSuccess();
  };

  const sourceOptions: { key: PostSource; icon: React.ReactNode; label: string; disabled?: boolean; onClick: () => void }[] = [
    { key: 'MY_ROOM', icon: <Home className="w-4 h-4" />, label: 'Phòng đang thuê', disabled: !myRoom, onClick: selectMyRoom },
    { key: 'PLATFORM_ROOM', icon: <Building2 className="w-4 h-4" />, label: 'Phòng trên sàn', onClick: selectPlatformSource },
    { key: 'UNLISTED_ROOM', icon: <UploadCloud className="w-4 h-4" />, label: 'Chưa có trên sàn', onClick: selectUnlistedRoom },
    { key: 'NO_ROOM', icon: <Compass className="w-4 h-4" />, label: 'Chưa có phòng', onClick: selectNoRoom },
  ];

  const priceSourceLabel =
    postSource === 'MY_ROOM'
      ? 'Theo hợp đồng'
      : postSource === 'PLATFORM_ROOM'
        ? 'Giá niêm yết'
        : postSource === 'UNLISTED_ROOM'
          ? 'Tiền phòng thực tế'
          : 'Ngân sách dự kiến';

  return (
    <>
      <Drawer
        title={
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-lg bg-stay-primary-subtle text-stay-primary flex items-center justify-center">
              <Users className="w-4 h-4" />
            </div>
            <span className="text-sm font-bold text-stay-text">Đăng tin tìm bạn ở ghép</span>
          </div>
        }
        open={open}
        onClose={onCancel}
        width="min(1000px, 95vw)"
        destroyOnClose
        styles={{ body: { paddingTop: 16 } }}
        footer={
          <div className="flex items-center justify-between gap-3 py-1">
            <div className="text-xs text-stay-text-secondary">
              {sharePrice ? (
                <>
                  Mỗi người đóng góp khoảng{' '}
                  <span className="font-bold text-stay-primary text-sm">{formatMoney(sharePrice)}</span>/tháng
                </>
              ) : (
                <span className="text-stay-text-muted">Chọn phòng hoặc nhập ngân sách để tính chi phí</span>
              )}
            </div>
            <div className="flex items-center gap-2">
              <Button onClick={onCancel} className="h-9 px-4 text-xs font-medium">
                Hủy bỏ
              </Button>
              <Button
                type="primary"
                onClick={handleOk}
                loading={isPending}
                className="h-9 px-6 bg-stay-primary hover:bg-stay-primary-hover text-xs font-semibold"
              >
                Đăng bài
              </Button>
            </div>
          </div>
        }
      >
        <Form
          form={form}
          layout="vertical"
          requiredMark={false}
          initialValues={{
            city: 'Hà Nội',
            district: 'Cầu Giấy',
            provinceId: 1,
            neededRoommates: 1,
            genderPreference: 'ANY',
            isNoSmoking: 'YES',
            isPetFriendly: 'NO',
            isAutoApprove: false,
          }}
          className="space-y-5"
        >
          {/* ============ BƯỚC 1: NGUỒN PHÒNG & VỊ TRÍ ============ */}
          <div className="space-y-3">
            <SectionTitle>1. Loại bài đăng & Nguồn phòng trọ</SectionTitle>
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
              {sourceOptions.map((opt) => (
                <button
                  key={opt.key}
                  type="button"
                  disabled={opt.disabled}
                  onClick={opt.onClick}
                  className={`h-10 rounded-lg border flex items-center justify-center gap-1.5 text-xs font-semibold transition-all ${opt.disabled
                    ? 'opacity-40 cursor-not-allowed border-stay-border text-stay-text-muted'
                    : postSource === opt.key
                      ? 'border-stay-primary bg-stay-primary-subtle text-stay-primary cursor-pointer'
                      : 'border-stay-border bg-stay-card-bg text-stay-text-secondary hover:border-stay-primary/40 cursor-pointer'
                    }`}
                >
                  {opt.icon}
                  <span className="truncate">{opt.label}</span>
                </button>
              ))}
            </div>

            {/* Phòng đang thuê */}
            {postSource === 'MY_ROOM' && myRoom && (
              <div className="rounded-xl border border-stay-border bg-stay-bg-app p-3.5 flex items-start gap-3">
                <div className="w-10 h-10 rounded-lg bg-stay-primary-subtle text-stay-primary flex items-center justify-center shrink-0">
                  <Home className="w-5 h-5" />
                </div>
                <div className="min-w-0 flex-1">
                  <div className="flex items-center gap-2">
                    <span className="font-semibold text-sm text-stay-text truncate">{myRoom.name}</span>
                    <Tag color="purple" className="m-0 text-[10px]">Đang thuê</Tag>
                  </div>
                  <p className="text-xs text-stay-text-muted mt-0.5 truncate">{myRoom.buildingName}</p>
                  <p className="text-xs text-stay-text-secondary mt-1 flex items-start gap-1">
                    <MapPin className="w-3.5 h-3.5 shrink-0 mt-0.5 text-stay-primary" />
                    <span className="line-clamp-2">{myRoom.address}</span>
                  </p>
                </div>
              </div>
            )}

            {/* Phòng trên sàn */}
            {postSource === 'PLATFORM_ROOM' &&
              (selectedPlatformRoom ? (
                <div className="rounded-xl border border-stay-border bg-stay-bg-app p-3 flex items-start gap-3">
                  {selectedPlatformRoom.coverImageUrl ? (
                    <img
                      src={selectedPlatformRoom.coverImageUrl}
                      alt={selectedPlatformRoom.name}
                      className="w-14 h-14 rounded-lg object-cover border border-stay-border shrink-0"
                    />
                  ) : (
                    <div className="w-14 h-14 rounded-lg bg-stay-primary-subtle text-stay-primary flex items-center justify-center shrink-0">
                      <Building2 className="w-6 h-6" />
                    </div>
                  )}
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center justify-between gap-2">
                      <span className="font-semibold text-sm text-stay-text truncate">{selectedPlatformRoom.name}</span>
                      <Button
                        size="small"
                        type="text"
                        icon={<RotateCcw className="w-3.5 h-3.5" />}
                        onClick={() => setPlatformModalOpen(true)}
                        className="text-xs text-stay-primary"
                      >
                        Đổi phòng
                      </Button>
                    </div>
                    <p className="text-xs text-stay-text-muted truncate">{selectedPlatformRoom.buildingName}</p>
                    <p className="text-xs text-stay-text-secondary mt-1 flex items-start gap-1">
                      <MapPin className="w-3.5 h-3.5 shrink-0 mt-0.5 text-stay-secondary" />
                      <span className="line-clamp-1">{selectedPlatformRoom.addressDetail}</span>
                    </p>
                  </div>
                </div>
              ) : (
                <button
                  type="button"
                  onClick={() => setPlatformModalOpen(true)}
                  className="w-full rounded-xl border border-dashed border-stay-border bg-stay-bg-app p-5 flex flex-col items-center gap-1.5 text-stay-text-secondary hover:border-stay-primary hover:text-stay-primary transition-all cursor-pointer"
                >
                  <Sparkles className="w-5 h-5" />
                  <span className="text-xs font-semibold">Chọn phòng trên sàn Roomi</span>
                </button>
              ))}

            {/* Phòng chưa có trên sàn: ÁP DỤNG CHÍNH XÁC KHỐI CHỌN VỊ TRÍ & ẢNH NHƯ CHỦ TRỌ */}
            {postSource === 'UNLISTED_ROOM' && (
              <div className="space-y-3 pt-1">
                <RoomLocationSection form={form} initialLat={21.0285} initialLng={105.8048} initialProvinceId={1} />

                {/* Khối upload ảnh thực tế của phòng */}
                <div className="rounded-xl border border-stay-border bg-stay-card-bg p-3.5 space-y-2.5">
                  <div className="flex items-center justify-between">
                    <input
                      ref={fileInputRef}
                      type="file"
                      multiple
                      accept="image/*"
                      className="hidden"
                      onChange={handleUploadFiles}
                    />
                    <Button
                      size="small"
                      type="dashed"
                      icon={<ImagePlus className="w-3.5 h-3.5" />}
                      loading={isUploadingImages}
                      onClick={() => fileInputRef.current?.click()}
                      className="text-xs text-stay-primary border-stay-primary/40 hover:border-stay-primary"
                    >
                      Tải ảnh lên
                    </Button>
                  </div>

                  {uploadedImages.length > 0 ? (
                    <div className="grid grid-cols-3 sm:grid-cols-6 gap-2 pt-1">
                      {uploadedImages.map((url, idx) => (
                        <div
                          key={idx}
                          className="relative group rounded-lg overflow-hidden border border-stay-border aspect-square bg-stay-bg-app shadow-2xs"
                        >
                          <img src={url} alt={`Ảnh ${idx + 1}`} className="w-full h-full object-cover" />
                          {idx === 0 && (
                            <span className="absolute top-1 left-1 bg-stay-primary text-white text-[9px] font-bold px-1.5 py-0.5 rounded shadow">
                              Ảnh bìa
                            </span>
                          )}
                          <button
                            type="button"
                            onClick={() => handleRemoveImage(idx)}
                            className="absolute top-1 right-1 w-5 h-5 rounded-full bg-red-600 text-white flex items-center justify-center opacity-0 group-hover:opacity-100 transition-opacity cursor-pointer shadow"
                            title="Xoá ảnh"
                          >
                            <X className="w-3 h-3" />
                          </button>
                        </div>
                      ))}
                    </div>
                  ) : (
                    <div
                      onClick={() => fileInputRef.current?.click()}
                      className="border border-dashed border-stay-border rounded-xl p-4 flex flex-col items-center justify-center gap-1.5 text-center cursor-pointer hover:border-stay-primary hover:bg-stay-primary-subtle/30 transition-all"
                    >
                      <ImagePlus className="w-6 h-6 text-stay-primary" />
                      <span className="text-xs font-semibold text-stay-text">Bấm vào đây để tải ảnh phòng</span>
                    </div>
                  )}
                </div>
              </div>
            )}

            {/* Chưa có phòng: chọn khu vực HOẶC chọn trên bản đồ */}
            {postSource === 'NO_ROOM' && (
              <div className="rounded-xl border border-stay-border bg-stay-card-bg p-3.5 space-y-3">
                <div className="grid grid-cols-2 gap-3">
                  <Form.Item
                    label={<span className="text-xs font-medium text-stay-text-secondary">Tỉnh / Thành phố</span>}
                    name="city"
                    rules={[{ required: true, message: 'Chọn tỉnh/thành' }]}
                    className="mb-0"
                  >
                    <Select options={CITY_OPTIONS} />
                  </Form.Item>
                  <Form.Item
                    label={
                      <div className="flex items-center justify-between w-full">
                        <span className="text-xs font-medium text-stay-text-secondary">Quận / Huyện</span>
                        {hasPickedFromMap && (
                          <span className="text-[10px] text-stay-primary font-medium">(Từ bản đồ)</span>
                        )}
                      </div>
                    }
                    name="district"
                    rules={[{ required: true, message: 'Chọn quận/huyện' }]}
                    className="mb-0"
                  >
                    <Select
                      options={DISTRICT_OPTIONS}
                      onChange={(val: string) => {
                        const c = DISTRICT_CENTROIDS[val];
                        if (c) setMapArea((prev) => ({ ...prev, latitude: c.lat, longitude: c.lng }));
                      }}
                    />
                  </Form.Item>
                </div>

                <Form.Item
                  label={<span className="text-xs font-medium text-stay-text-secondary">Khu vực mong muốn</span>}
                  name="roomAddress"
                  rules={[{ required: true, message: 'Nhập khu vực mong muốn' }]}
                  className="mb-0"
                >
                  <Input placeholder="VD: Gần ĐH Quốc Gia, đường Xuân Thủy..." />
                </Form.Item>

                {/* Dòng phân cách "HOẶC" */}
                <div className="relative pt-1 text-center">
                  <div className="absolute inset-0 flex items-center pt-1">
                    <div className="w-full border-t border-stay-border-subtle" />
                  </div>
                  <span className="relative bg-stay-card-bg px-2.5 text-[11px] font-medium text-stay-text-muted uppercase tracking-wider">
                    Hoặc
                  </span>
                </div>

                {/* Nút chọn trên bản đồ tự động điền vị trí */}
                <button
                  type="button"
                  onClick={openMapModal}
                  className={`w-full py-2.5 px-3 rounded-xl border flex items-center justify-between text-xs transition-all cursor-pointer ${hasPickedFromMap
                    ? 'border-stay-primary bg-stay-primary-subtle text-stay-primary'
                    : 'border-dashed border-stay-border bg-stay-bg-app text-stay-text-secondary hover:border-stay-primary hover:text-stay-primary'
                    }`}
                >
                  <div className="flex items-center gap-2.5 min-w-0">
                    <div className="w-7 h-7 rounded-lg bg-stay-primary-subtle text-stay-primary flex items-center justify-center shrink-0">
                      <Compass className="w-4 h-4" />
                    </div>
                    <div className="text-left min-w-0">
                      <div className="font-semibold text-stay-text truncate">
                        {hasPickedFromMap
                          ? `Đã khoanh vùng: Quận ${district} (Bán kính ${mapArea.radiusKm} km)`
                          : 'Chọn vị trí trên bản đồ'}
                      </div>
                      <div className="text-[11px] text-stay-text-muted truncate">
                        {hasPickedFromMap
                          ? 'Bấm để đổi tâm & bán kính trên bản đồ'
                          : 'Chọn tâm & bán kính để tự động điền vào ô nhập'}
                      </div>
                    </div>
                  </div>
                  <span className="text-xs font-semibold text-stay-primary shrink-0 pl-2">
                    {hasPickedFromMap ? 'Đổi vị trí ↗' : 'Mở bản đồ ↗'}
                  </span>
                </button>
              </div>
            )}
          </div>

          {/* ============ BƯỚC 2: 2 CỘT CÂN ĐỐI (CHI PHÍ & NỘI DUNG) ============ */}
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 pt-4 border-t border-stay-border-subtle">
            {/* CỘT TRÁI (~42%): CHI PHÍ & SỐ LƯỢNG */}
            <div className="lg:col-span-5 space-y-4">
              <SectionTitle>2. Chi phí & Số lượng người</SectionTitle>
              <div className="rounded-xl border border-stay-border bg-stay-card-bg divide-y divide-stay-border-subtle">
                <div className="flex items-center justify-between gap-3 px-3.5 py-3">
                  <div>
                    <div className="text-xs font-medium text-stay-text">Tiền phòng / tháng</div>
                    <div className="text-[11px] text-stay-text-muted">{priceSourceLabel}</div>
                  </div>
                  {postSource === 'NO_ROOM' || postSource === 'UNLISTED_ROOM' ? (
                    <Form.Item
                      name="budget"
                      rules={[
                        {
                          required: true,
                          message: postSource === 'UNLISTED_ROOM' ? 'Nhập tiền phòng thực tế' : 'Nhập ngân sách',
                        },
                      ]}
                      className="mb-0 w-40"
                    >
                      <InputNumber<number>
                        className="w-full"
                        placeholder="4.000.000"
                        min={500000}
                        step={100000}
                        formatter={(v) => `${v ?? ''}`.replace(/\B(?=(\d{3})+(?!\d))/g, '.')}
                        parser={(v) => Number((v ?? '').replace(/\./g, ''))}
                      />
                    </Form.Item>
                  ) : (
                    <span className="text-sm font-semibold text-stay-text">
                      {roomPrice ? formatMoney(roomPrice) : '—'}
                    </span>
                  )}
                </div>

                <div className="flex items-center justify-between gap-3 px-3.5 py-3">
                  <div>
                    <div className="text-xs font-medium text-stay-text">Số bạn cần tìm</div>
                    <div className="text-[11px] text-stay-text-muted">Chưa tính bạn</div>
                  </div>
                  <Form.Item name="neededRoommates" className="mb-0">
                    <Stepper min={1} max={5} />
                  </Form.Item>
                </div>
              </div>

              {/* Box tóm tắt tiền share */}
              {sharePrice && (
                <div className="rounded-xl p-3 bg-stay-primary-subtle border border-stay-primary/20 flex items-center justify-between text-xs text-stay-primary">
                  <span>Mỗi người dự kiến:</span>
                  <span className="font-bold text-sm">{formatMoney(sharePrice)}/tháng</span>
                </div>
              )}
            </div>

            {/* CỘT PHẢI (~58%): NỘI DUNG & TIÊU CHÍ */}
            <div className="lg:col-span-7 space-y-4">
              <SectionTitle>3. Nội dung & Tiêu chí bạn cùng phòng</SectionTitle>
              <div className="space-y-3">
                <Form.Item
                  name="title"
                  rules={[{ required: true, message: 'Vui lòng nhập tiêu đề' }]}
                  className="mb-0"
                >
                  <Input placeholder="Tiêu đề, VD: Tìm bạn nữ ở ghép phòng 25m² Cầu Giấy" />
                </Form.Item>

                <Form.Item
                  name="description"
                  rules={[{ required: true, message: 'Vui lòng nhập mô tả' }]}
                  className="mb-0"
                >
                  <Input.TextArea rows={3} placeholder="Mô tả về phòng, giờ giấc, nếp sinh hoạt mong muốn..." />
                </Form.Item>

                <div className="flex flex-wrap gap-1.5">
                  {QUICK_TAGS.map((tag) => (
                    <button
                      key={tag}
                      type="button"
                      onClick={() => {
                        const cur: string = form.getFieldValue('description') ?? '';
                        form.setFieldValue('description', cur ? `${cur}, ${tag.toLowerCase()}` : tag);
                      }}
                      className="text-[11px] px-2.5 py-0.5 rounded-full border border-stay-border text-stay-text-muted hover:text-stay-primary hover:border-stay-primary transition-all cursor-pointer"
                    >
                      + {tag}
                    </button>
                  ))}
                </div>

                <div className="space-y-2.5 pt-1">
                  <div className="flex items-center justify-between gap-3">
                    <span className="text-xs text-stay-text-secondary w-20 shrink-0">Giới tính</span>
                    <Form.Item name="genderPreference" className="mb-0 flex-1">
                      <ChipGroup options={GENDER_OPTIONS} />
                    </Form.Item>
                  </div>

                  <div className="flex items-center justify-between gap-3">
                    <span className="text-xs text-stay-text-secondary w-20 shrink-0">Hút thuốc</span>
                    <Form.Item name="isNoSmoking" className="mb-0 flex-1">
                      <ChipGroup options={SMOKING_OPTIONS} />
                    </Form.Item>
                  </div>

                  <div className="flex items-center justify-between gap-3">
                    <span className="text-xs text-stay-text-secondary w-20 shrink-0">Thú cưng</span>
                    <Form.Item name="isPetFriendly" className="mb-0 flex-1">
                      <ChipGroup options={PET_OPTIONS} />
                    </Form.Item>
                  </div>
                </div>

                <div className="rounded-xl border border-stay-border bg-stay-bg-app px-3.5 py-2.5 flex items-center justify-between gap-3">
                  <div className="flex items-center gap-2.5">
                    <ShieldCheck className="w-4 h-4 text-stay-primary shrink-0" />
                    <div>
                      <div className="text-xs font-semibold text-stay-text">Tự động chấp thuận ứng viên</div>
                      <div className="text-[11px] text-stay-text-muted">Ứng viên nộp đơn đạt tiêu chuẩn sẽ vào nhóm ngay</div>
                    </div>
                  </div>
                  <Form.Item name="isAutoApprove" valuePropName="checked" className="mb-0">
                    <Switch size="small" checkedChildren={<Zap className="w-2.5 h-2.5" />} />
                  </Form.Item>
                </div>
              </div>
            </div>
          </div>
        </Form>
      </Drawer>

      <RoomSelectModal
        open={platformModalOpen}
        onCancel={() => setPlatformModalOpen(false)}
        onSelect={handlePickPlatformRoom}
        selectedRoomId={selectedPlatformRoom?.id}
      />

      <Modal
        title={
          <div className="flex items-center gap-2 text-stay-text">
            <Compass className="w-4 h-4 text-stay-primary" />
            <span className="font-semibold text-sm">Khoanh vùng khu vực tìm phòng</span>
          </div>
        }
        open={mapModalOpen}
        onCancel={() => setMapModalOpen(false)}
        width={760}
        destroyOnClose
        footer={
          <div className="flex items-center justify-between">
            <span className="text-xs text-stay-text-secondary">
              Quận{' '}
              <strong className="text-stay-text">
                {findClosestDistrict(tempMapArea.latitude, tempMapArea.longitude)}
              </strong>{' '}
              • bán kính <strong className="text-stay-text">{tempMapArea.radiusKm} km</strong>
            </span>
            <div className="flex items-center gap-2">
              <Button onClick={() => setMapModalOpen(false)} className="text-xs">
                Hủy
              </Button>
              <Button
                type="primary"
                onClick={confirmMapArea}
                className="bg-stay-primary hover:bg-stay-primary-hover text-xs font-semibold"
              >
                Xác nhận vị trí
              </Button>
            </div>
          </div>
        }
      >
        <SearchAreaMapPicker value={tempMapArea} onChange={setTempMapArea} height={400} />
      </Modal>
    </>
  );
};
