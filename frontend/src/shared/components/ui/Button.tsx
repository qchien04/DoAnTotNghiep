import React from 'react';
import { Button as AntButton } from 'antd';
import type { ButtonProps as AntButtonProps } from 'antd';

export type ButtonVariant = 'primary' | 'bright-blue' | 'secondary' | 'outline' | 'ghost' | 'danger';
export type ButtonSize = 'sm' | 'md' | 'lg';

export interface ButtonProps extends Omit<AntButtonProps, 'type' | 'size' | 'loading' | 'variant'> {
  variant?: ButtonVariant;
  size?: ButtonSize | 'small' | 'middle' | 'large';
  fullWidth?: boolean;
  isLoading?: boolean;
  loading?: boolean;
  icon?: React.ReactNode;
  leftIcon?: React.ReactNode;
  rightIcon?: React.ReactNode;
  type?: ButtonVariant | AntButtonProps['type'];
  htmlType?: 'button' | 'submit' | 'reset';
}

export const Button: React.FC<ButtonProps> & {
  Group: typeof AntButton.Group;
} = ({
  children,
  variant,
  size = 'md',
  fullWidth = false,
  isLoading,
  loading,
  icon,
  leftIcon,
  rightIcon,
  className = '',
  type,
  ...props
}) => {
    const isButtonLoading = isLoading ?? loading ?? false;
    const leadingIcon = icon || leftIcon;

    const sizeMap: Record<string, string> = {
      sm: 'px-3 py-1.5 rounded-lg gap-1.5 h-auto',
      small: 'px-3 py-1.5 rounded-lg gap-1.5 h-auto text-xs font-medium',
      md: 'text-sm px-4 py-2 rounded-xl gap-2 font-medium h-auto',
      middle: 'text-sm px-4 py-2 rounded-xl gap-2 font-medium h-auto',
      lg: 'text-base px-6 py-2.5 rounded-xl gap-2.5 font-semibold h-auto',
      large: 'text-base px-6 py-2.5 rounded-xl gap-2.5 font-semibold h-auto',
    };

    const isTextType = type === 'text' || type === 'link';

    const resolvedVariant: ButtonVariant = isTextType
      ? 'ghost'
      : variant
        ? variant
        : type && ['primary', 'bright-blue', 'secondary', 'outline', 'ghost', 'danger'].includes(type as string)
          ? (type as ButtonVariant)
          : props.danger
            ? 'danger'
            : 'outline';

    const antType: AntButtonProps['type'] = isTextType
      ? (type as 'text' | 'link')
      : resolvedVariant === 'primary' ||
          resolvedVariant === 'bright-blue' ||
          resolvedVariant === 'secondary' ||
          resolvedVariant === 'danger'
        ? 'primary'
        : resolvedVariant === 'ghost'
          ? 'text'
          : 'default';

    const variantClasses: Record<ButtonVariant, string> = {
      primary:
        '!bg-stay-primary hover:!bg-stay-primary-hover !text-white hover:!text-white !border-none shadow-sm active:scale-[0.99] transition-all',
      'bright-blue':
        '!bg-stay-primary hover:!bg-stay-primary-hover !text-white hover:!text-white !border-none shadow-sm active:scale-[0.99] transition-all',
      secondary:
        '!bg-stay-secondary hover:!bg-stay-secondary-hover !text-white hover:!text-white !border-none shadow-sm active:scale-[0.99] transition-all',
      danger:
        '!bg-rose-600 hover:!bg-rose-700 !text-white hover:!text-white !border-none shadow-sm active:scale-[0.99] transition-all',
      outline:
        '!bg-stay-card-bg hover:!bg-stay-bg-app !text-stay-text hover:!text-stay-text !border !border-stay-border hover:!border-stay-primary/50 shadow-2xs active:scale-[0.99] transition-all',
      ghost: props.danger
        ? '!bg-transparent !text-rose-600 hover:!text-rose-700 !border-none !shadow-none active:scale-[0.99] transition-all'
        : '!bg-transparent !text-stay-text hover:!bg-stay-bg-app !border-none !shadow-none active:scale-[0.99] transition-all',
    };

    const finalVariantClass = variantClasses[resolvedVariant];

    return (
      <AntButton
        type={antType}
        loading={isButtonLoading}
        block={fullWidth}
        icon={leadingIcon}
        className={`inline-flex items-center justify-center cursor-pointer transition-all ${
          sizeMap[size] || sizeMap.md
        } ${finalVariantClass} ${className}`}
        {...props}
      >
        {children}
        {rightIcon && <span className="shrink-0 ml-1">{rightIcon}</span>}
      </AntButton>
    );
  };

Button.Group = AntButton.Group;

export default Button;
