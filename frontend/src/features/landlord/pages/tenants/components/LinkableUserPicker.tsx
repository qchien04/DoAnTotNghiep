import React, { useEffect, useState } from 'react';
import { Check, Search } from 'lucide-react';
import { Input, UserAvatar } from '@/shared/components';
import { useSearchLinkableUsers } from '@/shared/hooks';
import { LinkableUser } from '@/shared/types/landlord';

interface LinkableUserPickerProps {
  open: boolean;
  initialKeyword?: string;
  selectedUser: LinkableUser | null;
  onSelectUser: (user: LinkableUser | null) => void;
  placeholder?: string;
  emptyHint?: string;
}

export const LinkableUserPicker: React.FC<LinkableUserPickerProps> = ({
  open,
  initialKeyword = '',
  selectedUser,
  onSelectUser,
  placeholder = 'Tìm theo tên, email hoặc username...',
  emptyHint = 'Nhập tên, email hoặc username để hiện danh sách tài khoản khớp.',
}) => {
  const [keyword, setKeyword] = useState('');
  const [debouncedKeyword, setDebouncedKeyword] = useState('');

  useEffect(() => {
    if (open) {
      setKeyword(initialKeyword);
      setDebouncedKeyword(initialKeyword);
    }
  }, [open, initialKeyword]);

  useEffect(() => {
    const timer = setTimeout(() => {
      setDebouncedKeyword(keyword);
    }, 250);
    return () => clearTimeout(timer);
  }, [keyword]);

  const { users, isLoading } = useSearchLinkableUsers(debouncedKeyword, open);
  const hasKeyword = debouncedKeyword.trim().length > 0;

  const handleKeywordChange = (value: string) => {
    setKeyword(value);
    if (selectedUser) {
      onSelectUser(null);
    }
  };

  return (
    <div className="space-y-2.5">
      <Input
        prefix={<Search className="w-4 h-4 text-stay-text-muted" />}
        value={keyword}
        onChange={(e) => handleKeywordChange(e.target.value)}
        placeholder={placeholder}
        allowClear
        className="h-10"
      />

      {hasKeyword ? (
        <div className="border border-stay-border rounded-lg divide-y divide-stay-border bg-stay-card-bg max-h-56 overflow-y-auto">
          {isLoading ? (
            <div className="px-3 py-4 text-center text-sm text-stay-text-muted">
              Đang tìm kiếm...
            </div>
          ) : users.length === 0 ? (
            <div className="px-3 py-4 text-center text-sm text-stay-text-muted">
              Không tìm thấy tài khoản phù hợp
            </div>
          ) : (
            users.map((user) => {
              const isSelected = selectedUser != null && String(selectedUser.id) === String(user.id);
              const subText = user.email || user.username;
              return (
                <button
                  key={user.id}
                  type="button"
                  onClick={() => onSelectUser(user)}
                  className={`w-full flex items-center gap-3 px-3 py-2.5 text-left transition-colors ${
                    isSelected ? 'bg-stay-primary-subtle' : 'hover:bg-stay-bg-app'
                  }`}
                >
                  <UserAvatar name={user.fullName} avatarUrl={user.avatarUrl} size="sm" />
                  <div className="min-w-0 flex-1">
                    <div className="text-sm font-medium text-stay-text truncate">
                      {user.fullName}
                    </div>
                    <div className="text-xs text-stay-text-secondary truncate">
                      {subText}
                    </div>
                  </div>
                  {isSelected && <Check className="w-4 h-4 text-stay-primary shrink-0" />}
                </button>
              );
            })
          )}
        </div>
      ) : (
        <p className="text-xs text-stay-text-muted">{emptyHint}</p>
      )}
    </div>
  );
};
