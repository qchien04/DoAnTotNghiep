import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Modal,
  Form,
  Input,
  Select,
  Button,
  Switch,
  message,
} from '@/shared/components';
import { Tooltip } from 'antd';
import {
  HelpCircle,
  Upload,
  Image as ImageIcon,
  ImageOff,
  Plus,
  Trash2,
  Star,
} from 'lucide-react';
import { env } from '@/configs/env';
import { CreateRoomDto, Room } from '@/shared/types/landlord';
import {
  useBuildings,
  useBuildingDetail,
  useServices,
} from '@/shared/hooks';
import { landlordService } from '@/shared/services/landlordService';
import {
  formatServicePriceWithUnit,
  getBillingMethodInfo,
} from '@/shared/utils/serviceUtils';
import {
  getProvinceName,
  getWardName,
  isValidWardForProvince,
} from '@/shared/constants/vietnamLocations';
import { AmenitySelectorGrid } from '@/shared/components/ui/AmenityBadge';
import { RoomLocationSection } from '@/shared/components/ui/RoomLocationSection';

interface RoomFormModalProps {
  open: boolean;
  editingRoom: Room | null;
  confirmLoading: boolean;
  onCancel: () => void;
  onSubmit: (values: CreateRoomDto) => Promise<void>;
}

export const RoomFormModal: React.FC<RoomFormModalProps> = ({
  open,
  editingRoom,
  confirmLoading,
  onCancel,
  onSubmit,
}) => {
  const [form] = Form.useForm();
  const { services } = useServices();

  const watchedBuildingId = Form.useWatch('buildingId', form);
  const { building: selectedBuilding } = useBuildingDetail(watchedBuildingId);

  // Room Images & Services State
  const [imageUrls, setImageUrls] = useState<string[]>([]);
  const [hashByUrl, setHashByUrl] = useState<Record<string, string>>({});
  const [duplicateUrls, setDuplicateUrls] = useState<Record<string, boolean>>({});
  const [failedPreviewUrls, setFailedPreviewUrls] = useState<Record<string, boolean>>({});
  const [isProcessingFiles, setIsProcessingFiles] = useState(false);
  const [selectedServiceIds, setSelectedServiceIds] = useState<(number | string)[]>([]);
  const [selectedAddServiceId, setSelectedAddServiceId] = useState<number | string | undefined>(undefined);
  const servicesInitializedRef = useRef(false);
  const fileInputRef = useRef<HTMLInputElement>(null);

  const hasDuplicateImages = React.useMemo(() => {
    const seenHashes = new Set<string>();
    for (const url of imageUrls) {
      if (duplicateUrls[url]) return true;
      const hash = hashByUrl[url];
      if (hash) {
        if (seenHashes.has(hash)) return true;
        seenHashes.add(hash);
      }
    }
    return false;
  }, [imageUrls, hashByUrl, duplicateUrls]);

  const resolvePreviewUrl = (url: string) => {
    if (!url) return url;
    if (url.startsWith('/') && env.API_BASE_URL) {
      return `${env.API_BASE_URL}${url}`;
    }
    return url;
  };

  // Form initialization
  useEffect(() => {
    if (!open) {
      servicesInitializedRef.current = false;
      setSelectedAddServiceId(undefined);
      return;
    }
    if (editingRoom) {
      const effectiveLat = editingRoom.latitude ? Number(editingRoom.latitude) : 21.0285;
      const effectiveLng = editingRoom.longitude ? Number(editingRoom.longitude) : 105.8048;
      const initialImages =
        editingRoom.imageUrls && editingRoom.imageUrls.length > 0
          ? editingRoom.imageUrls
          : editingRoom.coverImageUrl
            ? [editingRoom.coverImageUrl]
            : [];
      setImageUrls(initialImages);
      setHashByUrl({});
      setDuplicateUrls({});
      setFailedPreviewUrls({});

      const parsedAmenities = editingRoom.amenities || [];
      const roomServiceIds = editingRoom.services
        ? (editingRoom.services as any[]).map((s: any) => s.id)
        : [];
      setSelectedServiceIds(roomServiceIds);
      servicesInitializedRef.current = true;

      const pId = editingRoom.provinceId ?? 1;
      const wId = isValidWardForProvince(editingRoom.wardId, pId || 1)
        ? editingRoom.wardId
        : undefined;

      form.setFieldsValue({
        buildingId: editingRoom.buildingId || null,
        provinceId: pId || 1,
        wardId: wId,
        province: getProvinceName(pId || 1),
        ward: wId ? getWardName(wId) : '',
        addressDetail: editingRoom.addressDetail || 'Hà Nội, Việt Nam',
        name: editingRoom.name,
        floor: editingRoom.floor ?? 1,
        area: editingRoom.area,
        listedPrice: editingRoom.listedPrice,
        standardDeposit: editingRoom.standardDeposit,
        maxCapacity: editingRoom.maxCapacity,
        amenities: parsedAmenities,
        description: editingRoom.description,
        status: editingRoom.status,
        furnishingLevel: editingRoom.furnishingLevel || 'BASIC',
        isPublic: Boolean(editingRoom.isPublic),
        latitude: effectiveLat,
        longitude: effectiveLng,
      });
    } else {
      form.resetFields();
      setImageUrls([]);
      setHashByUrl({});
      setDuplicateUrls({});
      setFailedPreviewUrls({});
      setSelectedServiceIds([]);
      form.setFieldsValue({
        buildingId: null,
        provinceId: 1,
        wardId: undefined,
        province: getProvinceName(1),
        ward: '',
        addressDetail: 'Hà Nội, Việt Nam',
        latitude: 21.0285,
        longitude: 105.8048,
        floor: 1,
        area: 25,
        maxCapacity: 2,
        listedPrice: 3500000,
        standardDeposit: 3500000,
        isPublic: true,
        amenities: ['Điều hòa', 'Nóng lạnh', 'Wi-Fi tốc độ cao'],
      });
    }
  }, [open, editingRoom, form]);

  useEffect(() => {
    if (open && !editingRoom && !servicesInitializedRef.current && services.length > 0) {
      servicesInitializedRef.current = true;
      setSelectedServiceIds(services.map((s: any) => s.id));
    }
  }, [open, editingRoom, services]);

  const catalogServices = useMemo(() => {
    const map = new Map<string, any>();
    (services || []).forEach((s: any) => {
      if (s?.id != null) map.set(String(s.id), s);
    });
    (editingRoom?.services || []).forEach((s: any) => {
      if (s?.id != null && !map.has(String(s.id))) {
        map.set(String(s.id), s);
      }
    });
    return Array.from(map.values());
  }, [services, editingRoom?.services]);

  const selectedServiceRows = useMemo(
    () =>
      selectedServiceIds
        .map((id) => catalogServices.find((s: any) => String(s.id) === String(id)))
        .filter(Boolean),
    [selectedServiceIds, catalogServices]
  );

  const availableServicesToAdd = useMemo(() => {
    const usedIds = new Set(selectedServiceIds.map((id) => String(id)));
    return catalogServices.filter((s: any) => !usedIds.has(String(s.id)));
  }, [catalogServices, selectedServiceIds]);

  const handleAddService = () => {
    if (!selectedAddServiceId) return;
    setSelectedServiceIds((prev) =>
      prev.some((id) => String(id) === String(selectedAddServiceId))
        ? prev
        : [...prev, selectedAddServiceId]
    );
    setSelectedAddServiceId(undefined);
  };

  const handleRemoveService = (serviceId: number | string) => {
    setSelectedServiceIds((prev) => prev.filter((id) => String(id) !== String(serviceId)));
  };

  useEffect(() => {
    if (selectedBuilding) {
      const lat = selectedBuilding.latitude ? Number(selectedBuilding.latitude) : 21.0285;
      const lng = selectedBuilding.longitude ? Number(selectedBuilding.longitude) : 105.8048;
      const pId = selectedBuilding.provinceId ?? 1;
      const wId = isValidWardForProvince(selectedBuilding.wardId, pId)
        ? selectedBuilding.wardId
        : undefined;

      form.setFieldsValue({
        provinceId: pId,
        wardId: wId,
        province: getProvinceName(pId),
        ward: wId ? getWardName(wId) : '',
        addressDetail: selectedBuilding.addressDetail || 'Hà Nội, Việt Nam',
        latitude: lat,
        longitude: lng,
      });
      message.info(`Đã nạp vị trí và địa chỉ từ tòa nhà: ${selectedBuilding.name}`);
    }
  }, [selectedBuilding, form]);

  const handleBuildingChange = (val: number | string | null) => {
    if (!val) {
      message.info('Đã chọn phòng độc lập. Hãy nhấp trực tiếp trên bản đồ để chọn vị trí phòng.');
    }
  };

  // Handlers for room images
  const handleFileUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const files = e.target.files;
    if (!files || files.length === 0) return;

    const fileList = Array.from(files);
    const validFiles: File[] = [];

    for (const file of fileList) {
      if (!file.type.startsWith('image/')) {
        message.warning(`Tệp ${file.name} không phải là hình ảnh.`);
        continue;
      }
      if (file.size > 15 * 1024 * 1024) {
        message.warning(`Tệp ${file.name} vượt quá 15MB.`);
        continue;
      }
      validFiles.push(file);
    }

    if (validFiles.length === 0) return;

    setIsProcessingFiles(true);
    try {
      const uploadedItems = await landlordService.uploadRoomImages(validFiles);
      if (uploadedItems && uploadedItems.length > 0) {
        const newUrls = uploadedItems.map((item) => item.watermarkedUrl).filter(Boolean);
        const newHashEntries: Record<string, string> = {};
        const newDuplicateEntries: Record<string, boolean> = {};
        uploadedItems.forEach((item) => {
          if (item.watermarkedUrl && item.imageHash) {
            newHashEntries[item.watermarkedUrl] = item.imageHash;
          }
          if (item.duplicateWithOtherLandlord) {
            if (item.watermarkedUrl) {
              newDuplicateEntries[item.watermarkedUrl] = true;
            }
            if (item.duplicateWarningMessage) {
              message.warning(item.duplicateWarningMessage);
            }
          }
        });
        setImageUrls((prev) => [...prev, ...newUrls]);
        setHashByUrl((prev) => ({ ...prev, ...newHashEntries }));
        if (Object.keys(newDuplicateEntries).length > 0) {
          setDuplicateUrls((prev) => ({ ...prev, ...newDuplicateEntries }));
        }
        message.success(`Đã tải lên ${newUrls.length} ảnh phòng thành công.`);
      }
    } catch (err: any) {
      message.error(err?.response?.data?.message || 'Tải lên ảnh phòng thất bại.');
    } finally {
      setIsProcessingFiles(false);
      if (fileInputRef.current) {
        fileInputRef.current.value = '';
      }
    }
  };

  const handleRemoveImage = (indexToRemove: number) => {
    setImageUrls((prev) => prev.filter((_, idx) => idx !== indexToRemove));
    message.info('Đã xóa ảnh.');
  };

  const handleSetCoverImage = (indexToCover: number) => {
    if (indexToCover === 0) return;
    setImageUrls((prev) => {
      const copy = [...prev];
      const [item] = copy.splice(indexToCover, 1);
      return [item, ...copy];
    });
    message.success('Đã chọn làm ảnh đại diện chính.');
  };

  const handleOk = async () => {
    const values = await form.validateFields();
    const coverImageUrl = imageUrls.length > 0 ? imageUrls[0] : undefined;
    const selectedAmenityNames: string[] = values.amenities || [];

    const isInheritingBuilding = Boolean(watchedBuildingId && selectedBuilding);
    const provinceId =
      isInheritingBuilding && selectedBuilding?.provinceId ? selectedBuilding.provinceId : values.provinceId;
    const rawWardId =
      isInheritingBuilding && selectedBuilding?.wardId && isValidWardForProvince(selectedBuilding.wardId, provinceId)
        ? selectedBuilding.wardId
        : values.wardId;
    const wardId = isValidWardForProvince(rawWardId, provinceId) ? rawWardId : undefined;
    const imageHashes = imageUrls.map((url) => hashByUrl[url] || '');
    await onSubmit({
      ...values,
      provinceId,
      wardId,
      amenities: selectedAmenityNames,
      serviceIds: selectedServiceIds,
      coverImageUrl,
      imageUrls,
      imageHashes,
    } as CreateRoomDto);
  };

  return (
    <Modal
      title={editingRoom ? `Cập nhật phòng: ${editingRoom.name}` : 'Thêm phòng trọ mới'}
      open={open}
      onOk={handleOk}
      onCancel={onCancel}
      confirmLoading={confirmLoading}
      okText={editingRoom ? 'Lưu thay đổi' : 'Xác nhận tạo phòng'}
      okButtonProps={{ disabled: hasDuplicateImages || isProcessingFiles }}
      cancelText="Hủy"
      width={940}
      centered
    >
      <Form
        form={form}
        layout="vertical"
        className="mt-4 space-y-4"
        initialValues={{
          floor: 1,
          area: 25,
          maxCapacity: 2,
          listedPrice: 3500000,
          standardDeposit: 3500000,
          furnishingLevel: 'BASIC',
          isPublic: true,
          amenities: ['Điều hòa', 'Nóng lạnh', 'Wi-Fi tốc độ cao'],
        }}
      >
        {/* SECTION 1: TÒA NHÀ & VỊ TRÍ - ĐỊA CHỈ (2 CỘT TỶ LỆ 6:4) */}
        <div className="space-y-3">

          <div className="space-y-3">
            <Form.Item
              label={
                <div className="flex items-center gap-1.5">
                  <span className="font-semibold text-stay-text text-sm">
                    Thuộc tòa nhà / Khu trọ
                  </span>
                  <Tooltip title="Chọn tòa nhà quản lý hoặc để trống nếu là phòng trọ / nhà riêng độc lập">
                    <HelpCircle className="w-3.5 h-3.5 text-stay-text-muted hover:text-stay-primary cursor-pointer inline" />
                  </Tooltip>
                </div>
              }
              name="buildingId"
              className="mb-2"
            >
              <Select.Infinite
                useQueryHook={useBuildings}
                allowClear
                placeholder="Chọn tòa nhà hoặc để trống nếu là phòng trọ độc lập"
                onChange={handleBuildingChange}
                className="w-full h-10"
                mapOption={(b: any) => ({
                  label: `🏢 ${b.name}${b.address ? ` (${b.address})` : ''}`,
                  value: b.id,
                })}
              />
            </Form.Item>

            {/* 2 CỘT TỶ LỆ KHOẢNG 6:4: 1 BÊN BẢN ĐỒ - 1 BÊN INPUT ĐỊA CHỈ */}
            <RoomLocationSection
              form={form}
              disabled={Boolean(watchedBuildingId)}
              initialLat={
                selectedBuilding?.latitude
                  ? Number(selectedBuilding.latitude)
                  : editingRoom?.latitude
                    ? Number(editingRoom.latitude)
                    : 21.0285
              }
              initialLng={
                selectedBuilding?.longitude
                  ? Number(selectedBuilding.longitude)
                  : editingRoom?.longitude
                    ? Number(editingRoom.longitude)
                    : 105.8048
              }
              initialProvinceId={selectedBuilding?.provinceId ?? editingRoom?.provinceId ?? 1}
              initialWardId={selectedBuilding?.wardId ?? editingRoom?.wardId}
            />
          </div>
        </div>

        {/* SECTION 2: QUY MÔ & TÀI CHÍNH */}
        <div className="space-y-3 pt-4 border-t border-stay-border-subtle">
          <div className="space-y-3">
            <Form.Item
              label={<span className="font-semibold text-stay-text text-sm">Tên phòng </span>}
              name="name"
              rules={[{ required: true, message: 'Vui lòng nhập tên phòng ' }]}
            >
              <Input placeholder="Ví dụ: Phòng 101, Phòng Studio ban công, P.202..." className="w-full h-10" />
            </Form.Item>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
              <Form.Item
                label={<span className="font-semibold text-stay-text text-sm">Tầng bố trí </span>}
                name="floor"
                rules={[{ required: true, message: 'Nhập tầng ' }]}
                initialValue={1}
              >
                <Input
                  type="number"
                  min={1}
                  suffix={<span className=" text-stay-text-muted font-medium">Tầng</span>}
                  className="w-full h-10"
                />
              </Form.Item>
              <Form.Item
                label={<span className="font-semibold text-stay-text text-sm">Diện tích phòng </span>}
                name="area"
                rules={[{ required: true, message: 'Nhập diện tích ' }]}
                initialValue={25}
              >
                <Input
                  type="number"
                  min={5}
                  suffix={<span className=" text-stay-text-muted font-medium">m²</span>}
                  className="w-full h-10"
                />
              </Form.Item>
              <Form.Item
                label={<span className="font-semibold text-stay-text text-sm">Sức chứa tối đa </span>}
                name="maxCapacity"
                rules={[{ required: true, message: 'Nhập sức chứa ' }]}
                initialValue={2}
              >
                <Input
                  type="number"
                  min={1}
                  suffix={<span className=" text-stay-text-muted font-medium">Người</span>}
                  className="w-full h-10"
                />
              </Form.Item>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <Form.Item
                label={<span className="font-semibold text-stay-text text-sm">Giá thuê phòng niêm yết </span>}
                name="listedPrice"
                rules={[{ required: true, message: 'Nhập giá thuê ' }]}
                initialValue={3500000}
              >
                <Input
                  type="number"
                  step={100000}
                  suffix={<span className="font-semibold text-stay-text">VNĐ/tháng</span>}
                  className="w-full h-10 font-medium"
                />
              </Form.Item>
              <Form.Item
                label={<span className="font-semibold text-stay-text text-sm">Tiền cọc tiêu chuẩn </span>}
                name="standardDeposit"
                rules={[{ required: true, message: 'Nhập tiền cọc ' }]}
                initialValue={3500000}
              >
                <Input
                  type="number"
                  step={100000}
                  suffix={<span className=" font-semibold text-stay-text">VNĐ</span>}
                  className="w-full h-10 font-medium"
                />
              </Form.Item>
            </div>

            {editingRoom && (
              <Form.Item label={<span className="font-semibold text-stay-text text-sm">Trạng thái phòng</span>} name="status">
                <Select
                  className="w-full h-10"
                  options={[
                    { label: 'Còn trống', value: 'AVAILABLE' },
                    { label: 'Đang thuê', value: 'OCCUPIED' },
                    { label: 'Ngừng sử dụng', value: 'STOPPED' },
                  ]}
                />
              </Form.Item>
            )}
          </div>
        </div>

        {/* SECTION 3: TIỆN NGHI & DỊCH VỤ */}
        <div className="space-y-3 pt-4 border-t border-stay-border-subtle">
          <div className="space-y-4">
            <Form.Item
              label={<span className="font-semibold text-stay-text text-sm">Mức độ nội thất</span>}
              name="furnishingLevel"
              initialValue="BASIC"
              className="mb-2"
            >
              <Select
                className="w-full h-10"
                options={[
                  { label: 'Đầy đủ nội thất', value: 'FULL' },
                  { label: 'Nội thất cơ bản', value: 'BASIC' },
                  { label: 'Phòng trống', value: 'EMPTY' },
                ]}
              />
            </Form.Item>

            <Form.Item
              name="amenities"
              className="mb-3"
            >
              <AmenitySelectorGrid />
            </Form.Item>

            <div className="space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="flex items-center gap-1.5">
                  <label className="font-semibold text-stay-text text-sm">
                    Dịch vụ tiện ích áp dụng
                  </label>
                  <Tooltip title="Khi lập hợp đồng mới cho phòng này, hệ thống sẽ gợi ý sẵn các dịch vụ này">
                    <HelpCircle className="w-3.5 h-3.5 text-stay-text-muted hover:text-stay-primary cursor-pointer inline" />
                  </Tooltip>
                </div>

                <div className="flex items-center gap-2 w-full sm:w-auto">
                  <Select
                    placeholder="Chọn dịch vụ để thêm..."
                    value={selectedAddServiceId}
                    onChange={(val) => setSelectedAddServiceId(val)}
                    allowClear
                    showSearch
                    optionFilterProp="label"
                    className="flex-1 sm:w-64 h-9"
                    options={availableServicesToAdd.map((s: any) => ({
                      value: s.id,
                      label: `${s.serviceName || s.name} (${formatServicePriceWithUnit(s)})`,
                    }))}
                  />
                  <Button
                    variant="outline"
                    icon={<Plus className="w-4 h-4" />}
                    onClick={handleAddService}
                    disabled={!selectedAddServiceId}
                    className="h-9 rounded-lg"
                  >
                    Thêm dịch vụ
                  </Button>
                </div>
              </div>

              {selectedServiceRows.length > 0 ? (
                <div className="border border-stay-border rounded-xl overflow-x-auto bg-stay-card-bg">
                  <table className="w-full text-left border-collapse text-sm">
                    <thead>
                      <tr className="bg-stay-bg-app border-b border-stay-border text-stay-text-secondary font-semibold">
                        <th className="py-2 px-3">Dịch vụ</th>
                        <th className="py-2 px-3">Cách tính</th>
                        <th className="py-2 px-3 text-right">Đơn giá áp dụng</th>
                        <th className="py-2 px-3 w-14 text-center">Xóa</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-stay-border-subtle">
                      {selectedServiceRows.map((srv: any) => {
                        const info = getBillingMethodInfo(
                          srv.billingMethod,
                          srv.chargingType,
                          srv.serviceName || srv.name,
                          srv.category
                        );
                        return (
                          <tr key={srv.id}>
                            <td className="py-2 px-3 font-medium text-stay-text">
                              {srv.serviceName || srv.name}
                            </td>
                            <td className="py-2 px-3 text-stay-text-secondary text-xs">
                              {info.shortLabel} ({srv.unit || 'kỳ'})
                            </td>
                            <td className="py-2 px-3 text-right font-medium text-stay-text tabular-nums">
                              {formatServicePriceWithUnit(srv)}
                            </td>
                            <td className="py-2 px-3 text-center">
                              <button
                                type="button"
                                onClick={() => handleRemoveService(srv.id)}
                                className="p-1.5 rounded-lg text-rose-500 hover:bg-rose-500/10 transition-colors cursor-pointer"
                                title="Xóa dịch vụ khỏi phòng"
                              >
                                <Trash2 className="w-4 h-4" />
                              </button>
                            </td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                </div>
              ) : (
                <div className="py-3 text-center text-xs text-stay-text-muted border border-dashed border-stay-border rounded-xl bg-stay-bg-app">
                  Chưa có dịch vụ nào. Chọn dịch vụ ở trên để thêm vào phòng.
                </div>
              )}

              <Form.Item
                label={<span className="font-semibold text-stay-text text-sm">Mô tả đặc điểm phòng & ghi chú</span>}
                name="description"
                className="mb-0"
              >
                <Input.TextArea
                  rows={2}
                  placeholder="Mô tả đặc điểm phòng, hướng cửa sổ, ánh sáng, ban công, không gian xung quanh..."
                  className="w-full p-2.5 rounded-xl "
                />
              </Form.Item>
            </div>

            {/* CÀI ĐẶT CÔNG KHAI PHÒNG LÊN TRANG CHỦ */}
            <div className="pt-1">
              <div className="flex items-center justify-between p-3 bg-stay-card-bg border border-stay-border rounded-xl">
                <div className="pr-4">
                  <div className="font-semibold text-stay-text text-sm flex items-center gap-1.5">
                    <span>Công khai phòng lên trang chủ</span>
                    <Tooltip title="Cho phép người thuê tìm kiếm và liên hệ xem phòng trên trang chủ">
                      <HelpCircle className="w-3.5 h-3.5 text-stay-text-muted hover:text-stay-primary cursor-pointer inline" />
                    </Tooltip>
                  </div>
                </div>
                <Form.Item
                  name="isPublic"
                  valuePropName="checked"
                  className="mb-0"
                >
                  <Switch />
                </Form.Item>
              </div>
            </div>
          </div>
        </div>

        {/* SECTION 4: HÌNH ẢNH PHÒNG TRỌ THỰC TẾ */}
        <div className="space-y-3 pt-4 border-t border-stay-border-subtle">
          <div className="flex items-center justify-between">
            <h3 className="text-sm font-semibold text-stay-text flex items-center gap-2">

            </h3>
            {imageUrls.length > 0 && (
              <button
                type="button"
                onClick={() => {
                  setImageUrls([]);
                  setHashByUrl({});
                  setDuplicateUrls({});
                }}
                className="text-xs text-rose-500 hover:text-rose-600 transition-colors cursor-pointer"
              >
                Xóa tất cả ảnh
              </button>
            )}
          </div>

          <div className="space-y-4">
            {/* Thanh công cụ: Tải file từ máy tính & Nhập URL ảnh */}
            <div className="flex flex-col sm:flex-row gap-3">
              <input
                ref={fileInputRef}
                type="file"
                accept="image/*"
                multiple
                className="hidden"
                style={{ display: 'none' }}
                onChange={handleFileUpload}
              />
              <Button
                variant="outline"
                icon={<Upload className="w-4 h-4" />}
                onClick={() => fileInputRef.current?.click()}
                loading={isProcessingFiles}
                className="h-10 px-4 font-medium flex items-center gap-2 shrink-0 "
              >
                Tải ảnh từ máy tính
              </Button>
            </div>

            {/* Danh sách ảnh hoặc Trạng thái trống */}
            {imageUrls.length === 0 ? (
              <div
                className="border-2 border-dashed border-stay-border rounded-xl p-8 flex flex-col items-center justify-center text-center hover:border-stay-primary/50 transition-colors cursor-pointer bg-stay-card-bg/40"
              >
                <div className="w-12 h-12 rounded-full bg-stay-bg-app flex items-center justify-center text-stay-text-muted mb-2 border border-stay-border">
                  <ImageIcon className="w-6 h-6" />
                </div>
                <p className=" font-medium text-stay-text mb-1">
                  Chưa có hình ảnh nào cho phòng trọ này
                </p>
              </div>
            ) : (
              <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 gap-3 pt-1">
                {imageUrls.map((url, idx) => {
                  const isCover = idx === 0;
                  const isBroken = Boolean(failedPreviewUrls[url]);
                  return (
                    <div
                      key={`${url}-${idx}`}
                      className="group relative aspect-4/3 rounded-xl overflow-hidden border border-stay-border bg-stay-card-bg shadow-xs"
                    >
                      {isBroken ? (
                        <div className="w-full h-full flex flex-col items-center justify-center gap-1.5 bg-stay-bg-app text-stay-text-muted p-2 text-center">
                          <ImageOff className="w-6 h-6 text-rose-500" />
                          <span className="text-[11px] font-medium">Không tải được ảnh xem trước</span>
                        </div>
                      ) : (
                        <img
                          src={resolvePreviewUrl(url)}
                          alt={`Ảnh phòng ${idx + 1}`}
                          className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300"
                          onError={() => {
                            setFailedPreviewUrls((prev) => ({ ...prev, [url]: true }));
                          }}
                        />
                      )}

                      {/* Huy hiệu ảnh bìa */}
                      {isCover && (
                        <div className="absolute top-2 left-2 px-2 py-0.5 rounded-md bg-emerald-600/90 text-white text-[11px] font-semibold flex items-center gap-1 shadow-xs backdrop-blur-xs">
                          <Star className="w-3 h-3 fill-current" />
                          <span>Ảnh đại diện</span>
                        </div>
                      )}

                      {/* Các nút thao tác khi hover */}
                      <div className="absolute inset-0 bg-black/50 opacity-0 group-hover:opacity-100 transition-opacity flex items-center justify-center gap-2 p-2 backdrop-blur-2xs">
                        {!isCover && (
                          <button
                            type="button"
                            title="Đặt làm ảnh đại diện"
                            onClick={() => handleSetCoverImage(idx)}
                            className="p-1.5 rounded-lg bg-stay-card-bg text-stay-text hover:scale-110 transition-all shadow-sm cursor-pointer"
                          >
                            <Star className="w-4 h-4 text-amber-500 fill-amber-500" />
                          </button>
                        )}
                        <button
                          type="button"
                          title="Xóa ảnh"
                          onClick={() => handleRemoveImage(idx)}
                          className="p-1.5 rounded-lg bg-rose-500/90 hover:bg-rose-600 text-white hover:scale-110 transition-all shadow-sm cursor-pointer"
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      </div>

                      {/* Đánh số thứ tự ảnh */}
                      <div className="absolute bottom-1.5 right-1.5 px-1.5 py-0.5 rounded bg-black/60 text-white text-[10px]">
                        #{idx + 1}
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        </div>
      </Form>
    </Modal>
  );
};
