import React, { useRef } from 'react';
import { Image } from 'antd';
import { ImagePlus, Loader2 } from 'lucide-react';
import { ChatMessage } from '@/shared/types/chat';

interface ChatMessageBubbleProps {
  msg: ChatMessage;
  isOwn: boolean;
  variant?: 'page' | 'dock';
}

export const ChatMessageBubble: React.FC<ChatMessageBubbleProps> = ({
  msg,
  isOwn,
  variant = 'page',
}) => {
  if (msg.type === 'IMAGE') {
    const sizeClass =
      variant === 'dock' ? 'max-w-[200px] max-h-[200px]' : 'max-w-[260px] max-h-[260px]';

    return (
      <div
        className={`overflow-hidden rounded-2xl border border-stay-border bg-stay-card-bg ${
          isOwn ? 'rounded-br-none' : 'rounded-bl-none'
        }`}
      >
        <Image
          src={msg.content}
          alt="Hình ảnh tin nhắn"
          className={`block object-cover ${sizeClass}`}
          preview={{ mask: 'Xem ảnh' }}
        />
      </div>
    );
  }

  return (
    <div
      className={`text-sm leading-relaxed break-words whitespace-pre-wrap rounded-2xl ${
        variant === 'dock' ? 'px-3 py-2' : 'px-3.5 py-2.5'
      } ${
        isOwn
          ? 'bg-stay-primary text-white rounded-br-none'
          : 'bg-stay-card-bg text-stay-text border border-stay-border rounded-bl-none'
      }`}
    >
      {msg.content}
    </div>
  );
};

interface ChatImageUploadButtonProps {
  disabled?: boolean;
  loading?: boolean;
  onSelectFiles: (files: File[]) => void;
  className?: string;
}

export const ChatImageUploadButton: React.FC<ChatImageUploadButtonProps> = ({
  disabled,
  loading,
  onSelectFiles,
  className = '',
}) => {
  const fileInputRef = useRef<HTMLInputElement>(null);

  const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const files = e.target.files ? Array.from(e.target.files) : [];
    e.target.value = '';
    if (files.length > 0) {
      onSelectFiles(files);
    }
  };

  return (
    <>
      <input
        ref={fileInputRef}
        type="file"
        accept="image/png,image/jpeg,image/webp,image/gif"
        multiple
        className="hidden"
        onChange={handleChange}
      />
      <button
        type="button"
        disabled={disabled || loading}
        onClick={() => fileInputRef.current?.click()}
        title="Gửi ảnh"
        aria-label="Gửi ảnh"
        className={`inline-flex items-center justify-center rounded-xl border border-stay-border text-stay-text-secondary hover:text-stay-primary hover:border-stay-primary hover:bg-stay-bg-app disabled:opacity-45 disabled:cursor-not-allowed transition-colors cursor-pointer shrink-0 ${className}`}
      >
        {loading ? <Loader2 className="w-4 h-4 animate-spin" /> : <ImagePlus className="w-4 h-4" />}
      </button>
    </>
  );
};

export const extractPastedImageFiles = (e: React.ClipboardEvent): File[] => {
  const items = e.clipboardData?.items;
  if (!items) return [];
  const files: File[] = [];
  for (let i = 0; i < items.length; i++) {
    const item = items[i];
    if (item.kind === 'file' && item.type.startsWith('image/')) {
      const file = item.getAsFile();
      if (file) files.push(file);
    }
  }
  return files;
};
