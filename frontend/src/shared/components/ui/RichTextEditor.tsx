import React from 'react';
import ReactQuill from 'react-quill-new';
import 'react-quill-new/dist/quill.snow.css';

const QUILL_MODULES = {
  toolbar: [
    [{ header: [2, 3, false] }],
    ['bold', 'italic', 'underline', 'strike'],
    [{ color: [] }],
    [{ list: 'ordered' }, { list: 'bullet' }],
    ['clean'],
  ],
};

const QUILL_WRAPPER_CLASS = [
  'rounded-lg overflow-hidden border border-stay-border bg-stay-card-bg',
  '[&_.ql-toolbar.ql-snow]:border-0 [&_.ql-toolbar.ql-snow]:border-b [&_.ql-toolbar.ql-snow]:border-stay-border [&_.ql-toolbar.ql-snow]:bg-stay-bg-app',
  '[&_.ql-container.ql-snow]:border-0 [&_.ql-container.ql-snow]:font-sans [&_.ql-container.ql-snow]:text-sm [&_.ql-container.ql-snow]:text-stay-text',
  '[&_.ql-editor]:min-h-[160px] [&_.ql-editor]:max-h-[280px] [&_.ql-editor]:overflow-y-auto',
  '[&_.ql-editor.ql-blank::before]:text-stay-text-muted [&_.ql-editor.ql-blank::before]:not-italic',
  '[&_.ql-stroke]:stroke-stay-text-secondary [&_.ql-fill]:fill-stay-text-secondary [&_.ql-picker]:text-stay-text',
  '[&_.ql-picker-options]:bg-stay-card-bg [&_.ql-picker-options]:border-stay-border',
].join(' ');

interface RichTextEditorProps {
  value?: string;
  onChange?: (val: string) => void;
  placeholder?: string;
}

export const RichTextEditor: React.FC<RichTextEditorProps> = ({
  value = '',
  onChange,
  placeholder = 'Nhập nội dung điều khoản, quy định hợp đồng...',
}) => (
  <div className={QUILL_WRAPPER_CLASS}>
    <ReactQuill
      theme="snow"
      value={value}
      onChange={(html) => onChange?.(html.replace(/<[^>]+>/g, '').trim() ? html : '')}
      modules={QUILL_MODULES}
      placeholder={placeholder}
    />
  </div>
);

interface RichTextViewerProps {
  content?: string | null;
  className?: string;
}

export const RichTextViewer: React.FC<RichTextViewerProps> = ({ content, className = '' }) => {
  if (!content) return null;
  return (
    <div
      className={`[&_.ql-container.ql-snow]:border-0 [&_.ql-container.ql-snow]:font-sans [&_.ql-editor]:font-sans [&_.ql-editor]:text-sm [&_.ql-editor]:leading-relaxed [&_.ql-editor]:text-stay-text [&_.ql-editor]:p-0 [&_.ql-editor_*]:font-sans! ${className}`}
    >
      <ReactQuill theme="snow" value={content} readOnly modules={{ toolbar: false }} />
    </div>
  );
};
