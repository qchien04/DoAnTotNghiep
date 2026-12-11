import React from 'react';
import { ExternalLink, FileText } from 'lucide-react';
import { Image } from 'antd';

export const isPdfEvidenceUrl = (url: string): boolean => {
  const cleanUrl = url.split('?')[0].split('#')[0].toLowerCase();
  return cleanUrl.endsWith('.pdf');
};

export const extractEvidenceFileName = (url: string): string => {
  const cleanUrl = url.split('?')[0].split('#')[0];
  const segments = cleanUrl.split('/').filter(Boolean);
  return segments[segments.length - 1] || 'tai-lieu.pdf';
};

interface ReportEvidenceListProps {
  files?: string[] | null;
}

/** Hiển thị danh sách tệp bằng chứng gồm ảnh (có xem phóng to) và tài liệu PDF */
export const ReportEvidenceList: React.FC<ReportEvidenceListProps> = ({ files }) => {
  const validFiles = (files || []).filter(Boolean);
  if (validFiles.length === 0) return null;

  const imageUrls = validFiles.filter((url) => !isPdfEvidenceUrl(url));
  const pdfUrls = validFiles.filter((url) => isPdfEvidenceUrl(url));

  return (
    <div className="space-y-3">
      {imageUrls.length > 0 && (
        <Image.PreviewGroup>
          <div className="flex flex-wrap gap-2.5">
            {imageUrls.map((url, idx) => (
              <Image
                key={`${url}-${idx}`}
                src={url}
                alt={`Ảnh bằng chứng ${idx + 1}`}
                width={84}
                height={84}
                className="object-cover rounded-lg border border-stay-border"
              />
            ))}
          </div>
        </Image.PreviewGroup>
      )}

      {pdfUrls.length > 0 && (
        <div className="rounded-lg border border-stay-border bg-stay-card-bg divide-y divide-stay-border-subtle">
          {pdfUrls.map((url, idx) => (
            <div
              key={`${url}-${idx}`}
              className="flex items-center justify-between gap-3 px-3.5 py-2.5"
            >
              <div className="flex items-center gap-2.5 min-w-0">
                <FileText className="w-4 h-4 text-stay-primary shrink-0" />
                <div className="min-w-0">
                  <div className="text-[14px] font-medium text-stay-text truncate">
                    Tài liệu PDF #{idx + 1}
                  </div>
                  <div className="text-[12px] text-stay-text-secondary truncate">
                    {extractEvidenceFileName(url)}
                  </div>
                </div>
              </div>
              <a
                href={url}
                target="_blank"
                rel="noreferrer"
                className="inline-flex items-center gap-1.5 text-[13px] font-medium text-stay-primary hover:underline shrink-0"
              >
                <span>Mở xem</span>
                <ExternalLink className="w-3.5 h-3.5" />
              </a>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
