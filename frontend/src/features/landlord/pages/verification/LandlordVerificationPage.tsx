import React, { useEffect, useState } from 'react';
import { RefreshCw, Upload, X } from 'lucide-react';
import { Button, Image, Input, Modal, Select, Spin, Tag, message } from 'antd';
import { landlordVerificationService } from '@/shared/services/landlordVerificationService';
import {
  LandlordVerificationResponse,
  LandlordVerificationStatus,
  LandlordVerificationType,
} from '@/shared/types/landlordVerification';
import { useAuthStore } from '@/stores/useAuthStore';
import { VerifiedLandlordBadge } from '@/shared/components';
import { SecureImage } from '@/shared/components/ui/SecureImage';

const VERIFICATION_OPTIONS: {
  value: LandlordVerificationType;
  label: string;
}[] = [
  { value: 'OWNERSHIP_CERTIFICATE', label: 'Sổ đỏ / Sổ hồng' },
  { value: 'AUTHORIZATION_CONTRACT', label: 'Hợp đồng ủy quyền' },
];

const STATUS_TAG_MAP: Record<LandlordVerificationStatus, { label: string; color: string }> = {
  VERIFIED: { label: 'Đã xác minh', color: 'green' },
  PENDING: { label: 'Chờ duyệt', color: 'gold' },
  REJECTED: { label: 'Bị từ chối', color: 'red' },
  UNVERIFIED: { label: 'Chưa xác minh', color: 'default' },
};

export const LandlordVerificationPage: React.FC = () => {
  const { user, fetchProfile } = useAuthStore();

  const [isLoading, setIsLoading] = useState<boolean>(true);
  const [isSubmitting, setIsSubmitting] = useState<boolean>(false);
  const [verificationData, setVerificationData] = useState<LandlordVerificationResponse | null>(null);
  const [isModalOpen, setIsModalOpen] = useState<boolean>(false);

  const [verificationType, setVerificationType] =
    useState<LandlordVerificationType>('OWNERSHIP_CERTIFICATE');
  const [propertyAddress, setPropertyAddress] = useState<string>('');
  const [documentNumber, setDocumentNumber] = useState<string>('');
  const [notes, setNotes] = useState<string>('');
  const [selectedFiles, setSelectedFiles] = useState<File[]>([]);
  const [filePreviews, setFilePreviews] = useState<string[]>([]);

  useEffect(() => {
    loadStatus();
  }, []);

  const loadStatus = async () => {
    try {
      setIsLoading(true);
      const data = await landlordVerificationService.getStatus();
      setVerificationData(data);
    } catch (err) {
      console.error('Không thể tải trạng thái xác minh:', err);
    } finally {
      setIsLoading(false);
    }
  };

  const handleOpenModal = () => {
    if (verificationData) {
      if (verificationData.verificationType) {
        setVerificationType(verificationData.verificationType);
      }
      setPropertyAddress(verificationData.propertyAddress || '');
      setDocumentNumber(verificationData.documentNumber || '');
      setNotes(verificationData.notes || '');
    }
    setSelectedFiles([]);
    setFilePreviews([]);
    setIsModalOpen(true);
  };

  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    if (!e.target.files) return;
    const newFiles = Array.from(e.target.files);

    const validFiles = newFiles.filter((file) => {
      const isImg = file.type.startsWith('image/');
      const isLt15M = file.size / 1024 / 1024 < 15;
      if (!isImg) {
        message.error(`Tệp ${file.name} không phải hình ảnh hợp lệ`);
        return false;
      }
      if (!isLt15M) {
        message.error(`Tệp ${file.name} vượt quá 15MB`);
        return false;
      }
      return true;
    });

    setSelectedFiles((prev) => [...prev, ...validFiles]);
    setFilePreviews((prev) => [...prev, ...validFiles.map((f) => URL.createObjectURL(f))]);
  };

  const handleRemoveFile = (index: number) => {
    setSelectedFiles((prev) => prev.filter((_, i) => i !== index));
    setFilePreviews((prev) => prev.filter((_, i) => i !== index));
  };

  const handleSubmit = async (e?: React.FormEvent) => {
    e?.preventDefault();

    if (selectedFiles.length === 0) {
      message.warning('Vui lòng chọn ít nhất 1 ảnh giấy tờ');
      return;
    }

    try {
      setIsSubmitting(true);
      const res = await landlordVerificationService.submitVerification({
        verificationType,
        propertyAddress: propertyAddress.trim(),
        documentNumber: documentNumber.trim(),
        notes: notes.trim(),
        files: selectedFiles,
      });

      message.success('Đã gửi hồ sơ xác minh');
      setVerificationData(res);
      setSelectedFiles([]);
      setFilePreviews([]);
      setIsModalOpen(false);
      await fetchProfile();
    } catch (err: unknown) {
      const apiErr = err as { response?: { data?: { message?: string } }; message?: string };
      message.error(apiErr?.response?.data?.message || apiErr?.message || 'Không thể gửi hồ sơ');
    } finally {
      setIsSubmitting(false);
    }
  };

  if (isLoading) {
    return (
      <div className="py-16 flex items-center justify-center">
        <Spin size="large" />
      </div>
    );
  }

  const currentStatus: LandlordVerificationStatus =
    verificationData?.status || (user?.landlordVerified ? 'VERIFIED' : 'UNVERIFIED');
  const statusTag = STATUS_TAG_MAP[currentStatus];

  const renderFormFields = () => (
    <div className="space-y-4">
      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        <div className="space-y-1.5">
          <label className="text-sm font-medium text-stay-text block">
            Loại tài liệu <span className="text-rose-500">*</span>
          </label>
          <Select
            value={verificationType}
            onChange={(val) => setVerificationType(val)}
            options={VERIFICATION_OPTIONS}
            className="w-full h-[40px]"
          />
        </div>

        <div className="space-y-1.5">
          <label className="text-sm font-medium text-stay-text block">Số hiệu giấy tờ</label>
          <Input
            value={documentNumber}
            onChange={(e) => setDocumentNumber(e.target.value)}
            placeholder="VD: GCN-2024-001"
            className="h-[40px] rounded-[8px]"
          />
        </div>
      </div>

      <div className="space-y-1.5">
        <label className="text-sm font-medium text-stay-text block">Địa chỉ nhà trọ</label>
        <Input
          value={propertyAddress}
          onChange={(e) => setPropertyAddress(e.target.value)}
          placeholder="Số nhà, đường, phường/xã, quận/huyện..."
          className="h-[40px] rounded-[8px]"
        />
      </div>

      <div className="space-y-1.5">
        <label className="text-sm font-medium text-stay-text block">Ghi chú</label>
        <Input.TextArea
          rows={2}
          value={notes}
          onChange={(e) => setNotes(e.target.value)}
          placeholder="Ghi chú thêm (nếu có)"
          className="rounded-[8px]"
        />
      </div>

      <div className="space-y-2">
        <label className="text-sm font-medium text-stay-text block">
          Ảnh giấy tờ <span className="text-rose-500">*</span>
        </label>

        <div className="flex flex-wrap items-center gap-3">
          <input
            type="file"
            id="landlord-doc-upload"
            multiple
            accept="image/jpeg,image/png,image/webp"
            onChange={handleFileChange}
            className="hidden"
          />
          <label htmlFor="landlord-doc-upload">
            <span className="inline-flex items-center gap-2 px-4 h-[38px] rounded-[8px] border border-stay-border bg-stay-bg text-sm font-medium text-stay-text hover:border-stay-primary hover:text-stay-primary transition-colors cursor-pointer">
              <Upload className="w-4 h-4" />
              Chọn ảnh giấy tờ
            </span>
          </label>
          <span className="text-xs text-stay-text-muted">JPG, PNG, WEBP (tối đa 15MB/ảnh)</span>
        </div>

        {selectedFiles.length > 0 && (
          <div className="grid grid-cols-3 sm:grid-cols-5 gap-3 pt-2">
            {filePreviews.map((previewUrl, index) => (
              <div
                key={index}
                className="relative rounded-lg overflow-hidden border border-stay-border bg-stay-bg"
              >
                <img
                  src={previewUrl}
                  alt={`Preview ${index + 1}`}
                  className="w-full h-20 object-cover"
                />
                <button
                  type="button"
                  onClick={() => handleRemoveFile(index)}
                  className="absolute top-1 right-1 p-1 rounded-full bg-black/60 hover:bg-black/80 text-white cursor-pointer"
                  title="Xóa ảnh"
                >
                  <X className="w-3 h-3" />
                </button>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );

  return (
    <div className="w-full space-y-4">
      {/* Thanh công cụ trên cùng đồng bộ với các trang danh sách/quản lý */}
      <div className="p-4 rounded-[8px] bg-stay-card-bg border border-stay-border flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-2.5 flex-wrap">
          <Tag color={statusTag.color} className="m-0 px-2.5 py-0.5 text-xs font-medium">
            {statusTag.label}
          </Tag>
          {currentStatus === 'VERIFIED' && <VerifiedLandlordBadge size="md" />}
        </div>

        <div className="flex items-center gap-2">
          <Button
            icon={<RefreshCw className="w-4 h-4" />}
            onClick={loadStatus}
            className="h-[38px] rounded-[8px]"
          >
            Làm mới
          </Button>
          {currentStatus !== 'UNVERIFIED' && (
            <Button
              type="primary"
              icon={<Upload className="w-4 h-4" />}
              onClick={handleOpenModal}
              className="h-[38px] rounded-[8px] font-medium"
            >
              {currentStatus === 'REJECTED' ? 'Nộp lại hồ sơ' : 'Cập nhật giấy tờ'}
            </Button>
          )}
        </div>
      </div>

      {/* Nếu đã nộp: hiển thị 1 khung thống nhất */}
      {currentStatus !== 'UNVERIFIED' ? (
        <div className="rounded-[8px] bg-stay-card-bg border border-stay-border p-5 space-y-5">
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5 text-sm">
            <div>
              <span className="text-xs text-stay-text-muted block mb-1">Loại tài liệu</span>
              <span className="font-medium text-stay-text">
                {verificationData?.verificationTypeDisplay || 'Sổ đỏ / Sổ hồng'}
              </span>
            </div>
            <div>
              <span className="text-xs text-stay-text-muted block mb-1">Số hiệu giấy tờ</span>
              <span className="font-medium text-stay-text">
                {verificationData?.documentNumber || '—'}
              </span>
            </div>
            <div className="sm:col-span-2">
              <span className="text-xs text-stay-text-muted block mb-1">Địa chỉ nhà trọ</span>
              <span className="font-medium text-stay-text">
                {verificationData?.propertyAddress || '—'}
              </span>
            </div>
            {verificationData?.notes && (
              <div className="sm:col-span-2 lg:col-span-4">
                <span className="text-xs text-stay-text-muted block mb-1">Ghi chú</span>
                <span className="text-stay-text">{verificationData.notes}</span>
              </div>
            )}
            {currentStatus === 'REJECTED' && (
              <div className="sm:col-span-2 lg:col-span-4">
                <span className="text-xs text-rose-600 dark:text-rose-400 font-medium block mb-1">
                  Lý do từ chối
                </span>
                <span className="text-rose-600 dark:text-rose-400">
                  {verificationData?.rejectionReason ||
                    user?.landlordRejectionReason ||
                    'Giấy tờ chưa hợp lệ'}
                </span>
              </div>
            )}
          </div>

          <div className="pt-4 border-t border-stay-border space-y-3">
            <span className="text-sm font-medium text-stay-text block">
              Ảnh tài liệu ({verificationData?.documents?.length || 0})
            </span>

            {verificationData?.documents && verificationData.documents.length > 0 ? (
              <Image.PreviewGroup>
                <div className="grid grid-cols-2 sm:grid-cols-4 md:grid-cols-6 gap-3">
                  {verificationData.documents.map((doc) => (
                    <div
                      key={doc.id}
                      className="rounded-lg overflow-hidden border border-stay-border bg-stay-bg"
                    >
                      <SecureImage
                        src={doc.viewUrl}
                        alt={doc.originalFilename}
                        className="w-full h-24 object-cover cursor-zoom-in"
                      />
                    </div>
                  ))}
                </div>
              </Image.PreviewGroup>
            ) : (
              <span className="text-sm text-stay-text-muted">Chưa có ảnh tài liệu.</span>
            )}
          </div>
        </div>
      ) : (
        /* Nếu chưa từng nộp: form AntD gọn 1 khối */
        <form
          onSubmit={handleSubmit}
          className="rounded-[8px] bg-stay-card-bg border border-stay-border p-5 space-y-5"
        >
          {renderFormFields()}
          <div className="pt-4 border-t border-stay-border flex justify-end">
            <Button
              type="primary"
              htmlType="submit"
              loading={isSubmitting}
              disabled={selectedFiles.length === 0}
              icon={<Upload className="w-4 h-4" />}
              className="h-[40px] px-5 rounded-[8px] font-medium"
            >
              Gửi hồ sơ xác minh
            </Button>
          </div>
        </form>
      )}

      {/* Modal cập nhật / nộp lại hồ sơ */}
      <Modal
        title={currentStatus === 'REJECTED' ? 'Nộp lại hồ sơ xác minh' : 'Cập nhật giấy tờ xác minh'}
        open={isModalOpen}
        onCancel={() => setIsModalOpen(false)}
        width={680}
        footer={[
          <Button key="cancel" onClick={() => setIsModalOpen(false)} className="rounded-[8px]">
            Hủy
          </Button>,
          <Button
            key="submit"
            type="primary"
            loading={isSubmitting}
            disabled={selectedFiles.length === 0}
            onClick={() => handleSubmit()}
            className="rounded-[8px]"
          >
            Gửi hồ sơ
          </Button>,
        ]}
      >
        <div className="pt-2">{renderFormFields()}</div>
      </Modal>
    </div>
  );
};

export default LandlordVerificationPage;
