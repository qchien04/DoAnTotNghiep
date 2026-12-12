import React, { useEffect, useState } from 'react';
import { Image } from 'antd';
import apiClient from '@/shared/services/api';

interface SecureImageProps {
  src: string;
  alt?: string;
  className?: string;
}

/**
 * Tải ảnh từ endpoint bảo mật (có gửi Bearer token qua apiClient)
 * và chuyển thành Blob URL để Ant Design Image / PreviewGroup hiển thị được.
 */
export const SecureImage: React.FC<SecureImageProps> = ({ src, alt, className }) => {
  const [blobUrl, setBlobUrl] = useState<string>('');
  const [loading, setLoading] = useState<boolean>(true);
  const [hasError, setHasError] = useState<boolean>(false);

  useEffect(() => {
    if (!src) {
      setLoading(false);
      setHasError(true);
      return;
    }

    let isMounted = true;
    let createdUrl = '';

    const loadImage = async () => {
      setLoading(true);
      setHasError(false);
      try {
        const res = await apiClient.get(src, { responseType: 'blob' });
        createdUrl = URL.createObjectURL(res.data);
        if (isMounted) {
          setBlobUrl(createdUrl);
        }
      } catch {
        if (isMounted) {
          setHasError(true);
        }
      } finally {
        if (isMounted) {
          setLoading(false);
        }
      }
    };

    loadImage();

    return () => {
      isMounted = false;
      if (createdUrl) {
        URL.revokeObjectURL(createdUrl);
      }
    };
  }, [src]);

  if (loading) {
    return <div className={`${className || 'w-full h-32'} bg-stay-bg animate-pulse`} />;
  }

  if (hasError || !blobUrl) {
    return (
      <div
        className={`${className || 'w-full h-32'} bg-stay-bg flex items-center justify-center text-xs text-stay-text-muted px-2 text-center`}
      >
        Không tải được ảnh
      </div>
    );
  }

  return <Image src={blobUrl} alt={alt} className={className} />;
};
