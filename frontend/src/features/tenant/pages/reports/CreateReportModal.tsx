import React, { useEffect, useRef, useState } from 'react';
import { Modal, Select, Spin, message } from 'antd';
import { ImagePlus, Search, Trash2, UserCheck, X } from 'lucide-react';
import { BadWarningBadge, Button, Input } from '@/shared/components';
import { useCreateReport, useSearchReportTargetUsers } from '@/shared/hooks';
import { fileService } from '@/shared/services/fileService';
import { DisputeReportType } from '@/shared/types/admin';
import { User } from '@/shared/types/auth';

interface CreateReportModalProps {
  open: boolean;
  onClose: () => void;
}

const VIOLATION_OPTIONS: { value: DisputeReportType; label: string }[] = [
  { value: 'DEPOSIT_FRAUD', label: 'Lừa đảo tiền cọc' },
  { value: 'FAKE_INFO', label: 'Thông tin ảo / sai sự thật' },
  { value: 'HARASSMENT', label: 'Quấy rối / Đe dọa' },
  { value: 'OTHER', label: 'Vi phạm khác' },
];

const getRoleLabel = (role?: string): string => {
  if (role === 'ROLE_LANDLORD') return 'Chủ trọ';
  if (role === 'ROLE_TENANT') return 'Người thuê';
  return 'Thành viên';
};

export const CreateReportModal: React.FC<CreateReportModalProps> = ({ open, onClose }) => {
  const { createReport, isSubmitting } = useCreateReport();

  const [userKeyword, setUserKeyword] = useState('');
  const [debouncedKeyword, setDebouncedKeyword] = useState('');
  const [selectedUser, setSelectedUser] = useState<User | null>(null);
  const [violationType, setViolationType] = useState<DisputeReportType>('DEPOSIT_FRAUD');
  const [description, setDescription] = useState('');
  const [evidenceImages, setEvidenceImages] = useState<string[]>([]);
  const [isUploading, setIsUploading] = useState(false);

  const fileInputRef = useRef<HTMLInputElement | null>(null);

  useEffect(() => {
    const timer = setTimeout(() => setDebouncedKeyword(userKeyword.trim()), 300);
    return () => clearTimeout(timer);
  }, [userKeyword]);

  const { pageInfo, isLoading: isSearching } = useSearchReportTargetUsers(
    debouncedKeyword,
    open && !selectedUser,
  );
  const searchResults = pageInfo?.items ?? [];

  const handleResetAndClose = () => {
    setUserKeyword('');
    setDebouncedKeyword('');
    setSelectedUser(null);
    setViolationType('DEPOSIT_FRAUD');
    setDescription('');
    setEvidenceImages([]);
    onClose();
  };

  const handleUploadFiles = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const files = Array.from(e.target.files || []);
    e.target.value = '';
    if (files.length === 0) return;

    const remaining = 5 - evidenceImages.length;
    if (remaining <= 0) {
      message.warning('Chỉ được đính kèm tối đa 5 ảnh bằng chứng.');
      return;
    }

    const toUpload = files.slice(0, remaining);
    try {
      setIsUploading(true);
      const urls = await fileService.uploadMultipleImages(toUpload, 'reports');
      setEvidenceImages((prev) => [...prev, ...urls]);
    } catch {
      message.error('Tải ảnh bằng chứng thất bại, vui lòng thử lại.');
    } finally {
      setIsUploading(false);
    }
  };

  const handleSubmit = async () => {
    if (!selectedUser?.id) {
      message.warning('Vui lòng tìm và chọn tài khoản bị tố cáo.');
      return;
    }
    if (!description.trim() || description.trim().length < 10) {
      message.warning('Vui lòng nhập mô tả chi tiết ít nhất 10 ký tự.');
      return;
    }

    await createReport({
      landlordId: Number(selectedUser.id),
      violationType,
      description: description.trim(),
      evidenceImages,
    });
    handleResetAndClose();
  };

  return (
    <Modal
      open={open}
      onCancel={handleResetAndClose}
      footer={null}
      width={620}
      destroyOnClose
      title={<span className="text-base font-semibold text-stay-text">Gửi tố cáo vi phạm mới</span>}
    >
      <div className="space-y-4 pt-2">
        {/* 1. Chọn tài khoản bị tố cáo */}
        <div className="space-y-2">
          <label className="text-xs font-semibold text-stay-text block">
            Tài khoản bị tố cáo <span className="text-rose-500">*</span>
          </label>

          {selectedUser ? (
            <div className="flex items-center justify-between gap-3 p-3 rounded-xl bg-stay-bg-app border border-stay-primary/40">
              <div className="flex items-center gap-3 min-w-0">
                <div className="w-10 h-10 rounded-full overflow-hidden bg-stay-primary-subtle border border-stay-border flex items-center justify-center shrink-0">
                  {selectedUser.avatarUrl ? (
                    <img
                      src={selectedUser.avatarUrl}
                      alt={selectedUser.fullName}
                      className="w-full h-full object-cover"
                    />
                  ) : (
                    <span className="font-bold text-stay-primary text-sm">
                      {(selectedUser.fullName || selectedUser.username || 'U').charAt(0).toUpperCase()}
                    </span>
                  )}
                </div>
                <div className="min-w-0">
                  <div className="flex items-center gap-2 flex-wrap">
                    <span className="font-semibold text-sm text-stay-text truncate">
                      {selectedUser.fullName}
                    </span>
                    <span className="text-xs text-stay-text-secondary">@{selectedUser.username}</span>
                    <BadWarningBadge
                      hasWarning={selectedUser.hasBadWarning}
                      warningCount={selectedUser.warningCount}
                      warningNote={selectedUser.warningNote}
                    />
                  </div>
                  <span className="text-xs text-stay-text-muted">
                    {getRoleLabel(selectedUser.role)}
                    {selectedUser.phone ? ` · ${selectedUser.phone}` : ''}
                  </span>
                </div>
              </div>

              <button
                type="button"
                onClick={() => setSelectedUser(null)}
                className="p-1.5 rounded-lg hover:bg-stay-card-bg text-stay-text-secondary hover:text-stay-text cursor-pointer shrink-0"
                title="Chọn tài khoản khác"
              >
                <X className="w-4 h-4" />
              </button>
            </div>
          ) : (
            <div className="space-y-2">
              <div className="relative">
                <Search className="w-4 h-4 text-stay-text-muted absolute left-3 top-1/2 -translate-y-1/2" />
                <Input
                  value={userKeyword}
                  onChange={(e) => setUserKeyword(e.target.value)}
                  placeholder="Tìm theo tên, @username hoặc email..."
                  className="pl-9 h-10"
                />
              </div>

              <div className="max-h-48 overflow-y-auto rounded-xl border border-stay-border bg-stay-bg-app divide-y divide-stay-border-subtle">
                {isSearching ? (
                  <div className="py-6 flex justify-center">
                    <Spin size="small" />
                  </div>
                ) : searchResults.length === 0 ? (
                  <p className="py-4 px-3 text-xs text-center text-stay-text-muted m-0">
                    Không tìm thấy tài khoản phù hợp.
                  </p>
                ) : (
                  searchResults.map((u) => (
                    <button
                      key={u.id}
                      type="button"
                      onClick={() => setSelectedUser(u)}
                      className="w-full px-3 py-2.5 flex items-center justify-between gap-2 hover:bg-stay-card-bg text-left transition-colors cursor-pointer"
                    >
                      <div className="flex items-center gap-2.5 min-w-0">
                        <div className="w-8 h-8 rounded-full overflow-hidden bg-stay-primary-subtle border border-stay-border flex items-center justify-center shrink-0">
                          {u.avatarUrl ? (
                            <img
                              src={u.avatarUrl}
                              alt={u.fullName}
                              className="w-full h-full object-cover"
                            />
                          ) : (
                            <span className="font-semibold text-xs text-stay-primary">
                              {(u.fullName || u.username || 'U').charAt(0).toUpperCase()}
                            </span>
                          )}
                        </div>
                        <div className="min-w-0">
                          <div className="flex items-center gap-1.5 flex-wrap">
                            <span className="text-sm font-medium text-stay-text truncate">
                              {u.fullName}
                            </span>
                            <BadWarningBadge
                              hasWarning={u.hasBadWarning}
                              warningCount={u.warningCount}
                              warningNote={u.warningNote}
                            />
                          </div>
                          <span className="text-xs text-stay-text-secondary block truncate">
                            @{u.username} · {getRoleLabel(u.role)}
                          </span>
                        </div>
                      </div>
                      <UserCheck className="w-4 h-4 text-stay-primary shrink-0" />
                    </button>
                  ))
                )}
              </div>
            </div>
          )}
        </div>

        {/* 2. Loại vi phạm */}
        <div className="space-y-1.5">
          <label className="text-xs font-semibold text-stay-text block">
            Loại vi phạm <span className="text-rose-500">*</span>
          </label>
          <Select
            value={violationType}
            onChange={(val) => setViolationType(val)}
            options={VIOLATION_OPTIONS}
            className="w-full"
          />
        </div>

        {/* 3. Mô tả chi tiết */}
        <div className="space-y-1.5">
          <label className="text-xs font-semibold text-stay-text block">
            Mô tả sự việc & bằng chứng <span className="text-rose-500">*</span>
          </label>
          <textarea
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            rows={4}
            maxLength={2000}
            placeholder="Trình bày cụ thể hành vi vi phạm, thời gian xảy ra, số tiền liên quan (nếu có)..."
            className="w-full rounded-xl border border-stay-border bg-stay-card-bg px-3.5 py-2.5 text-sm text-stay-text placeholder:text-stay-text-muted focus:outline-none focus:border-stay-primary resize-none"
          />
          <span className="text-[11px] text-stay-text-muted block text-right">
            {description.length}/2000 ký tự
          </span>
        </div>

        {/* 4. Ảnh bằng chứng */}
        <div className="space-y-2">
          <div className="flex items-center justify-between">
            <label className="text-xs font-semibold text-stay-text">
              Ảnh bằng chứng (tối đa 5 ảnh)
            </label>
            <button
              type="button"
              disabled={isUploading || evidenceImages.length >= 5}
              onClick={() => fileInputRef.current?.click()}
              className="inline-flex items-center gap-1.5 text-xs font-medium text-stay-primary hover:underline disabled:opacity-50 cursor-pointer"
            >
              <ImagePlus className="w-3.5 h-3.5" />
              <span>{isUploading ? 'Đang tải...' : 'Thêm ảnh'}</span>
            </button>
            <input
              ref={fileInputRef}
              type="file"
              accept="image/*"
              multiple
              onChange={handleUploadFiles}
              className="hidden"
            />
          </div>

          {evidenceImages.length > 0 && (
            <div className="flex flex-wrap gap-2">
              {evidenceImages.map((url, idx) => (
                <div key={`${url}-${idx}`} className="relative group w-16 h-16">
                  <img
                    src={url}
                    alt={`Bằng chứng ${idx + 1}`}
                    className="w-full h-full object-cover rounded-lg border border-stay-border"
                  />
                  <button
                    type="button"
                    onClick={() =>
                      setEvidenceImages((prev) => prev.filter((_, i) => i !== idx))
                    }
                    className="absolute -top-1.5 -right-1.5 w-5 h-5 rounded-full bg-rose-600 text-white flex items-center justify-center opacity-90 hover:opacity-100 cursor-pointer"
                  >
                    <Trash2 className="w-3 h-3" />
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Actions */}
        <div className="flex items-center justify-end gap-2.5 pt-3 border-t border-stay-border-subtle">
          <Button variant="outline" size="sm" onClick={handleResetAndClose}>
            Hủy
          </Button>
          <Button
            variant="primary"
            size="sm"
            loading={isSubmitting || isUploading}
            onClick={handleSubmit}
          >
            Gửi tố cáo
          </Button>
        </div>
      </div>
    </Modal>
  );
};
