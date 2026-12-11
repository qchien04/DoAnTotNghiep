import React, { useState, useEffect, useRef, useMemo } from 'react';
import { Drawer, Modal, Form, Input, InputNumber, Switch, Button, message } from 'antd';
import { useCreatePost, useTenantContracts, useUploadMultipleImages } from '@/shared/hooks';
import { Room } from '@/shared/types/landlord';
import { SearchAreaMapPicker, SearchAreaValue } from '@/shared/components';
import { getProvinceById, getWardById, getProvinceName, getWardName } from '@/shared/constants/vietnamLocations';
import { reverseGeocodeLocation } from '@/shared/utils/locationGeocode';
import { RoomSelectModal } from './RoomSelectModal';
import { ChipGroup, Stepper } from './PostFormControls';
import { MyContractRoomSummary, PostSourceSection } from './PostSourceSection';
import {
  PostSource,
  DEFAULT_COORDS,
  GENDER_OPTIONS,
  SMOKING_OPTIONS,
  PET_OPTIONS,
  formatMoney,
  getPriceSourceLabel,
  extractLocationFromRoom,
} from '../utils/postFormUtils';

interface CreatePostModalProps {
  open: boolean;
  onCancel: () => void;
  onSuccess: () => void;
}

export const CreatePostModal: React.FC<CreatePostModalProps> = ({ open, onCancel, onSuccess }) => {
  const [form] = Form.useForm();
  const { createPost, isCreating: isPending } = useCreatePost();
  const { pageInfo: activeContractsPage } = useTenantContracts({ status: 'ACTIVE' });

  const activeContracts = useMemo(
    () => (activeContractsPage?.items ?? []).filter((c) => Boolean(c.room?.id)),
    [activeContractsPage?.items]
  );

  const [selectedMyContractId, setSelectedMyContractId] = useState<string | number | null>(null);
  const activeContract = useMemo(() => {
    if (activeContracts.length === 0) return undefined;
    if (selectedMyContractId != null) {
      const matched = activeContracts.find((c) => String(c.id) === String(selectedMyContractId));
      if (matched) return matched;
    }
    return activeContracts[0];
  }, [activeContracts, selectedMyContractId]);

  const myRoom: MyContractRoomSummary | null = useMemo(() => {
    if (!activeContract?.room?.id) return null;
    return {
      contractId: activeContract.id,
      id: String(activeContract.room.id),
      name: activeContract.room.name || 'Phòng đang thuê',
      buildingName: activeContract.room.buildingName || '',
      address: activeContract.room.fullAddress || '',
      monthlyRent: activeContract.rentPrice,
    };
  }, [activeContract]);

  const [postSource, setPostSource] = useState<PostSource>('NO_ROOM');
  const [selectedPlatformRoom, setSelectedPlatformRoom] = useState<Room | null>(null);
  const [platformModalOpen, setPlatformModalOpen] = useState(false);

  const [noRoomProvinceId, setNoRoomProvinceId] = useState<number>(1);
  const [hasPickedFromMap, setHasPickedFromMap] = useState(false);
  const [mapArea, setMapArea] = useState<SearchAreaValue>(DEFAULT_COORDS);
  const [mapModalOpen, setMapModalOpen] = useState(false);
  const [tempMapArea, setTempMapArea] = useState<SearchAreaValue>(DEFAULT_COORDS);
  const [isConfirmingMap, setIsConfirmingMap] = useState(false);

  const [uploadedImages, setUploadedImages] = useState<string[]>([]);
  const { uploadMultipleImages, isUploading: isUploadingImages } = useUploadMultipleImages();
  const fileInputRef = useRef<HTMLInputElement>(null);

  const wasOpenRef = useRef(false);
  const userChangedSourceRef = useRef(false);

  const neededRoommates: number = Form.useWatch('neededRoommates', form) ?? 1;
  const budget: number | undefined = Form.useWatch('budget', form);

  const roomPrice: number | undefined =
    postSource === 'MY_ROOM'
      ? myRoom?.monthlyRent
      : postSource === 'PLATFORM_ROOM'
        ? selectedPlatformRoom?.listedPrice
        : budget;

  const totalMembers = neededRoommates + 1;
  const sharePrice = roomPrice && roomPrice > 0 ? Math.round(roomPrice / totalMembers) : undefined;

  useEffect(() => {
    if (!open) {
      wasOpenRef.current = false;
      userChangedSourceRef.current = false;
      return;
    }

    if (!wasOpenRef.current) {
      wasOpenRef.current = true;
      userChangedSourceRef.current = false;

      form.resetFields();
      setSelectedPlatformRoom(null);
      setUploadedImages([]);
      setHasPickedFromMap(false);
      setMapArea(DEFAULT_COORDS);
      setNoRoomProvinceId(1);
      setSelectedMyContractId(activeContracts[0]?.id ?? null);

      const defaultProv = getProvinceById(1);
      form.setFieldsValue({
        neededRoommates: 1,
        genderPreference: 'ANY',
        isNoSmoking: 'YES',
        isPetFriendly: 'NO',
        isAutoApprove: false,
        provinceId: 1,
        noRoomProvinceId: 1,
        province: defaultProv?.name || 'Thành phố Hà Nội',
      });

      setPostSource(myRoom ? 'MY_ROOM' : 'NO_ROOM');
    }
  }, [open, myRoom, activeContracts, form]);

  useEffect(() => {
    if (open && myRoom && !userChangedSourceRef.current && postSource === 'NO_ROOM') {
      setPostSource('MY_ROOM');
    }
  }, [open, myRoom, postSource]);

  const handleSelectSource = (nextSource: PostSource) => {
    if (nextSource === 'MY_ROOM' && !myRoom) return;
    userChangedSourceRef.current = true;
    setPostSource(nextSource);

    if (nextSource === 'PLATFORM_ROOM' && !selectedPlatformRoom) {
      setPlatformModalOpen(true);
    } else if (nextSource === 'UNLISTED_ROOM' && !form.getFieldValue('provinceId')) {
      const defaultProv = getProvinceById(1);
      form.setFieldsValue({
        provinceId: 1,
        province: defaultProv?.name || 'Thành phố Hà Nội',
      });
    }
  };

  const handlePickPlatformRoom = (room: Room) => {
    userChangedSourceRef.current = true;
    setSelectedPlatformRoom(room);
    setPostSource('PLATFORM_ROOM');
  };

  const handleUploadFiles = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const files = Array.from(e.target.files || []);
    if (files.length === 0) return;
    if (uploadedImages.length + files.length > 8) {
      message.warning('Tối đa 8 ảnh phòng trọ cho mỗi bài đăng.');
      if (fileInputRef.current) fileInputRef.current.value = '';
      return;
    }

    try {
      const urls = await uploadMultipleImages(files, 'roommate-posts');
      if (urls && urls.length > 0) {
        setUploadedImages((prev) => [...prev, ...urls]);
        message.success(`Đã tải lên ${urls.length} ảnh phòng`);
      } else {
        message.warning('Không nhận được ảnh hợp lệ từ máy chủ.');
      }
    } catch {
      // Lỗi đã hiển thị trong hook
    } finally {
      if (fileInputRef.current) fileInputRef.current.value = '';
    }
  };

  const handleNoRoomProvinceChange = (provId: number) => {
    setNoRoomProvinceId(provId);
    setHasPickedFromMap(false);
    form.setFieldsValue({ noRoomWardId: undefined });
    const prov = getProvinceById(provId);
    if (prov?.lat && prov?.lng) {
      setMapArea((prev) => ({ ...prev, latitude: prov.lat!, longitude: prov.lng! }));
    }
  };

  const handleNoRoomWardChange = (wardId?: number) => {
    const ward = wardId ? getWardById(wardId) : undefined;
    if (ward?.lat && ward?.lng) {
      setMapArea((prev) => ({ ...prev, latitude: ward.lat!, longitude: ward.lng! }));
    }
  };

  const confirmMapArea = async () => {
    setIsConfirmingMap(true);
    try {
      const geo = await reverseGeocodeLocation(tempMapArea.latitude, tempMapArea.longitude);
      setMapArea(tempMapArea);
      setHasPickedFromMap(true);
      setNoRoomProvinceId(geo.provinceId);
      form.setFieldsValue({
        noRoomProvinceId: geo.provinceId,
        noRoomWardId: geo.wardId,
        roomAddress:
          form.getFieldValue('roomAddress')?.trim() ||
          `Khu vực ${geo.wardName ? `${geo.wardName}, ` : ''}${geo.provinceName} (Bán kính ${tempMapArea.radiusKm} km)`,
      });
    } catch {
      setMapArea(tempMapArea);
      setHasPickedFromMap(true);
    } finally {
      setIsConfirmingMap(false);
      setMapModalOpen(false);
    }
  };

  const handleOk = async () => {
    try {
      await form.validateFields();
    } catch {
      return;
    }

    if (postSource === 'MY_ROOM' && !myRoom) {
      message.warning('Không tìm thấy phòng đang thuê hợp lệ.');
      return;
    }
    if (postSource === 'PLATFORM_ROOM' && !selectedPlatformRoom) {
      message.warning('Vui lòng chọn một phòng trọ trên sàn Roomi.');
      return;
    }
    if (postSource === 'UNLISTED_ROOM' && uploadedImages.length === 0) {
      message.warning('Vui lòng tải lên ít nhất 1 ảnh phòng để người tìm ở ghép tham khảo.');
      return;
    }
    if (!sharePrice || sharePrice <= 0) {
      message.warning('Vui lòng nhập chi phí phòng hợp lệ để tính tiền chia sẻ.');
      return;
    }

    const values = form.getFieldsValue(true);
    const isUnlisted = postSource === 'UNLISTED_ROOM';
    const isNoRoom = postSource === 'NO_ROOM';
    const rawRoomId =
      postSource === 'MY_ROOM'
        ? myRoom?.id
        : postSource === 'PLATFORM_ROOM'
          ? selectedPlatformRoom?.id
          : null;

    const location =
      postSource === 'MY_ROOM' && myRoom
        ? { ...extractLocationFromRoom(myRoom), roomAddress: undefined }
        : postSource === 'PLATFORM_ROOM' && selectedPlatformRoom
          ? { ...extractLocationFromRoom(selectedPlatformRoom), roomAddress: undefined }
          : isUnlisted
            ? {
                city: getProvinceName(values.provinceId) || 'Thành phố Hà Nội',
                district: getWardName(values.wardId) || values.ward || '',
                roomAddress: values.addressDetail,
              }
            : {
                city: getProvinceName(values.noRoomProvinceId || noRoomProvinceId) || 'Thành phố Hà Nội',
                district: values.noRoomWardId ? getWardName(values.noRoomWardId) : '',
                roomAddress: values.roomAddress,
              };

    try {
      await createPost({
        title: values.title.trim(),
        description: values.description.trim(),
        postType: isNoRoom ? 'SEARCHING_ROOM' : 'HAS_ROOM',
        roomId: rawRoomId != null ? Number(rawRoomId) : null,
        roomAddress: location.roomAddress,
        totalRoomPrice: isNoRoom || isUnlisted ? Number(values.budget) : undefined,
        district: location.district,
        city: location.city,
        sharePrice,
        imageUrls: isUnlisted ? uploadedImages : undefined,
        neededRoommates: values.neededRoommates,
        genderPreference: values.genderPreference,
        isNoSmoking: values.isNoSmoking === 'YES',
        isPetFriendly: values.isPetFriendly === 'YES',
        isAutoApprove: Boolean(values.isAutoApprove),
        latitude: isUnlisted
          ? values.latitude
          : isNoRoom && hasPickedFromMap
            ? mapArea.latitude
            : undefined,
        longitude: isUnlisted
          ? values.longitude
          : isNoRoom && hasPickedFromMap
            ? mapArea.longitude
            : undefined,
        radiusKm: isNoRoom && hasPickedFromMap ? mapArea.radiusKm : undefined,
      });

      form.resetFields();
      setSelectedPlatformRoom(null);
      setHasPickedFromMap(false);
      setUploadedImages([]);
      onSuccess();
    } catch {
      // Lỗi đã hiển thị trong hook useCreatePost
    }
  };

  return (
    <>
      <Drawer
        title={<span className="text-base font-semibold text-stay-text">Đăng tin tìm bạn ở ghép</span>}
        open={open}
        onClose={onCancel}
        width="min(960px, 95vw)"
        destroyOnClose
        styles={{ body: { paddingTop: 20, paddingBottom: 24 } }}
        footer={
          <div className="flex flex-wrap items-center justify-between gap-3 py-1">
            <div className="text-[14px] text-stay-text-secondary">
              {sharePrice ? (
                <>
                  Chi phí dự kiến:{' '}
                  <span className="font-semibold text-stay-primary">{formatMoney(sharePrice)}</span>
                  /người/tháng ({totalMembers} người)
                </>
              ) : (
                'Chọn phòng hoặc nhập tiền phòng để tính chi phí chia sẻ'
              )}
            </div>
            <div className="flex items-center gap-2 ml-auto">
              <Button onClick={onCancel} disabled={isPending} className="h-9 px-4">
                Hủy
              </Button>
              <Button
                type="primary"
                onClick={handleOk}
                loading={isPending}
                disabled={isUploadingImages}
                className="h-9 px-5 bg-stay-primary hover:bg-stay-primary-hover font-medium"
              >
                Đăng bài
              </Button>
            </div>
          </div>
        }
      >
        <Form form={form} layout="vertical" requiredMark={false} className="space-y-4">
          <PostSourceSection
            form={form}
            postSource={postSource}
            onSelectSource={handleSelectSource}
            activeContracts={activeContracts}
            selectedContractId={activeContract?.id}
            onChangeContract={(val) => setSelectedMyContractId(val)}
            myRoom={myRoom}
            selectedPlatformRoom={selectedPlatformRoom}
            onOpenPlatformModal={() => setPlatformModalOpen(true)}
            uploadedImages={uploadedImages}
            isUploadingImages={isUploadingImages}
            fileInputRef={fileInputRef}
            onUploadFiles={handleUploadFiles}
            onRemoveImage={(idx) => setUploadedImages((prev) => prev.filter((_, i) => i !== idx))}
            noRoomProvinceId={noRoomProvinceId}
            onNoRoomProvinceChange={handleNoRoomProvinceChange}
            onNoRoomWardChange={handleNoRoomWardChange}
            hasPickedFromMap={hasPickedFromMap}
            mapArea={mapArea}
            onOpenMapModal={() => {
              setTempMapArea(mapArea);
              setMapModalOpen(true);
            }}
          />

          <section className="rounded-xl border border-stay-border bg-stay-card-bg p-4 sm:p-5 space-y-4">
            <h3 className="text-[15px] font-semibold text-stay-text">Nội dung bài đăng</h3>

            <Form.Item
              label={<span className="text-[14px] font-medium text-stay-text">Tiêu đề bài đăng</span>}
              name="title"
              rules={[
                { required: true, message: 'Vui lòng nhập tiêu đề bài đăng' },
                { min: 10, message: 'Tiêu đề cần ít nhất 10 ký tự' },
              ]}
              className="mb-0"
            >
              <Input
                size="large"
                showCount
                maxLength={120}
                placeholder="VD: Tìm 1 bạn nữ ở ghép phòng 25m² gần ĐH Quốc Gia"
              />
            </Form.Item>

            <Form.Item
              label={<span className="text-[14px] font-medium text-stay-text">Mô tả chi tiết</span>}
              name="description"
              rules={[{ required: true, message: 'Vui lòng nhập mô tả chi tiết' }]}
              className="mb-0"
            >
              <Input.TextArea
                rows={3}
                showCount
                maxLength={1000}
                placeholder="Mô tả tiện ích phòng, giờ giấc sinh hoạt và thói quen mong muốn ở bạn cùng phòng..."
              />
            </Form.Item>
          </section>

          <section className="rounded-xl border border-stay-border bg-stay-card-bg p-4 sm:p-5 space-y-4">
            <h3 className="text-[15px] font-semibold text-stay-text">Chi phí &amp; Số lượng người</h3>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 items-start">
              {postSource === 'NO_ROOM' || postSource === 'UNLISTED_ROOM' ? (
                <Form.Item
                  label={<span className="text-[14px] font-medium text-stay-text">Tiền phòng / tháng</span>}
                  name="budget"
                  rules={[
                    {
                      required: true,
                      message:
                        postSource === 'UNLISTED_ROOM'
                          ? 'Nhập tiền phòng thực tế'
                          : 'Nhập ngân sách dự kiến',
                    },
                  ]}
                  extra={
                    <span className="text-[13px] text-stay-text-secondary">
                      {getPriceSourceLabel(postSource)}
                    </span>
                  }
                  className="mb-0"
                >
                  <InputNumber<number>
                    size="large"
                    style={{ width: '100%' }}
                    placeholder="4.000.000"
                    min={200000}
                    step={100000}
                    formatter={(v) => `${v ?? ''}`.replace(/\B(?=(\d{3})+(?!\d))/g, '.')}
                    parser={(v) => Number((v ?? '').replace(/\./g, ''))}
                  />
                </Form.Item>
              ) : (
                <Form.Item
                  label={<span className="text-[14px] font-medium text-stay-text">Tiền phòng / tháng</span>}
                  extra={
                    <span className="text-[13px] text-stay-text-secondary">
                      {getPriceSourceLabel(postSource)}
                    </span>
                  }
                  className="mb-0"
                >
                  <div className="h-10 flex items-center text-[14px] font-semibold text-stay-text tabular-nums">
                    {roomPrice ? formatMoney(roomPrice) : '—'}
                  </div>
                </Form.Item>
              )}

              <Form.Item
                label={<span className="text-[14px] font-medium text-stay-text">Số bạn cần tìm</span>}
                name="neededRoommates"
                extra={
                  <span className="text-[13px] text-stay-text-secondary">
                    Tổng nhóm: {totalMembers} người (gồm bạn)
                  </span>
                }
                className="mb-0"
              >
                <Stepper min={1} max={5} />
              </Form.Item>

              <Form.Item
                label={<span className="text-[14px] font-medium text-stay-text">Chi phí mỗi người</span>}
                extra={
                  <span className="text-[13px] text-stay-text-secondary">
                    {roomPrice && sharePrice
                      ? `${formatMoney(roomPrice)} ÷ ${totalMembers} người`
                      : 'Chia đều theo tổng số người'}
                  </span>
                }
                className="mb-0"
              >
                <div className="h-10 flex items-center text-[14px] font-semibold text-stay-primary tabular-nums">
                  {sharePrice ? `${formatMoney(sharePrice)}/tháng` : '—'}
                </div>
              </Form.Item>
            </div>
          </section>

          <section className="rounded-xl border border-stay-border bg-stay-card-bg p-4 sm:p-5 space-y-4">
            <h3 className="text-[15px] font-semibold text-stay-text">Tiêu chí &amp; Duyệt ứng viên</h3>

            <div className="grid grid-cols-1 md:grid-cols-12 gap-4 items-start">
              <div className="md:col-span-3">
                <Form.Item
                  label={<span className="text-[14px] font-medium text-stay-text">Giới tính</span>}
                  name="genderPreference"
                  className="mb-0"
                >
                  <ChipGroup options={GENDER_OPTIONS} />
                </Form.Item>
              </div>

              <div className="md:col-span-4">
                <Form.Item
                  label={<span className="text-[14px] font-medium text-stay-text">Hút thuốc</span>}
                  name="isNoSmoking"
                  className="mb-0"
                >
                  <ChipGroup options={SMOKING_OPTIONS} />
                </Form.Item>
              </div>

              <div className="md:col-span-5">
                <Form.Item
                  label={<span className="text-[14px] font-medium text-stay-text">Thú cưng</span>}
                  name="isPetFriendly"
                  className="mb-0"
                >
                  <ChipGroup options={PET_OPTIONS} />
                </Form.Item>
              </div>
            </div>

            <div className="pt-4 border-t border-stay-border-subtle flex items-center justify-between gap-4">
              <div>
                <div className="text-[14px] font-medium text-stay-text">
                  Tự động chấp thuận ứng viên
                </div>
                <div className="text-[13px] text-stay-text-secondary">
                  Ứng viên đạt tiêu chí sẽ tự động vào nhóm
                </div>
              </div>
              <Form.Item name="isAutoApprove" valuePropName="checked" className="mb-0 shrink-0">
                <Switch />
              </Form.Item>
            </div>
          </section>
        </Form>
      </Drawer>

      <RoomSelectModal
        open={platformModalOpen}
        onCancel={() => setPlatformModalOpen(false)}
        onSelect={handlePickPlatformRoom}
        selectedRoomId={selectedPlatformRoom?.id}
      />

      <Modal
        title={<span className="text-base font-semibold text-stay-text">Khoanh vùng khu vực tìm phòng</span>}
        open={mapModalOpen}
        onCancel={() => setMapModalOpen(false)}
        width={760}
        destroyOnClose
        footer={
          <div className="flex items-center justify-between gap-3">
            <span className="text-[13px] text-stay-text-secondary">
              Bán kính tìm kiếm: <strong className="text-stay-text">{tempMapArea.radiusKm} km</strong>
            </span>
            <div className="flex items-center gap-2">
              <Button onClick={() => setMapModalOpen(false)}>Hủy</Button>
              <Button
                type="primary"
                loading={isConfirmingMap}
                onClick={confirmMapArea}
                className="bg-stay-primary hover:bg-stay-primary-hover font-medium"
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
