import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  AlertCircle,
  ArrowRight,
  CheckCircle2,
  Eye,
  EyeOff,
  KeyRound,
  Lock,
  Mail,
  Phone,
  User,
} from 'lucide-react';
import { useAuthStore } from '@/stores/useAuthStore';
import { authService } from '@/shared/services/authService';
import type { Role } from '@/shared/types/auth';

const ROLE_OPTIONS: { value: Role; label: string }[] = [
  { value: 'ROLE_TENANT', label: 'Khách thuê' },
  { value: 'ROLE_LANDLORD', label: 'Chủ trọ' },
];

export const RegisterPage: React.FC = () => {
  const [formData, setFormData] = useState<{
    username: string;
    password: string;
    fullName: string;
    email: string;
    phone: string;
    role: Role;
    otpCode: string;
  }>({
    username: '',
    password: '',
    fullName: '',
    email: '',
    phone: '',
    role: 'ROLE_TENANT',
    otpCode: '',
  });

  const [showPassword, setShowPassword] = useState(false);
  const [localError, setLocalError] = useState('');
  const [successMsg, setSuccessMsg] = useState('');
  const [otpInfoMsg, setOtpInfoMsg] = useState('');
  const [isSendingOtp, setIsSendingOtp] = useState(false);
  const [countdown, setCountdown] = useState(0);

  const { register, isLoading, error, clearError } = useAuthStore();
  const navigate = useNavigate();

  useEffect(() => {
    if (countdown <= 0) return;
    const timer = setTimeout(() => setCountdown((prev) => prev - 1), 1000);
    return () => clearTimeout(timer);
  }, [countdown]);

  const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    clearError();
    setLocalError('');
    setFormData((prev) => ({ ...prev, [e.target.name]: e.target.value }));
  };

  const handleRoleSelect = (role: Role) => {
    clearError();
    setLocalError('');
    setFormData((prev) => ({ ...prev, role }));
  };

  const handleSendOtp = async () => {
    if (!formData.email.trim() || !formData.email.includes('@')) {
      setLocalError('Vui lòng nhập địa chỉ email hợp lệ trước khi gửi mã OTP.');
      return;
    }

    clearError();
    setLocalError('');
    setIsSendingOtp(true);
    setOtpInfoMsg('');

    try {
      await authService.sendRegisterOtp(formData.email.trim());
      setOtpInfoMsg('Mã OTP gồm 6 chữ số đã được gửi tới email của bạn.');
      setCountdown(60);
    } catch (err: unknown) {
      const apiErr = err as { response?: { data?: { message?: string } } };
      setLocalError(apiErr.response?.data?.message || 'Không thể gửi mã OTP. Vui lòng thử lại sau.');
    } finally {
      setIsSendingOtp(false);
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSuccessMsg('');
    setLocalError('');

    if (!formData.otpCode || formData.otpCode.trim().length !== 6) {
      setLocalError('Vui lòng nhập đúng mã OTP gồm 6 chữ số đã được gửi qua email.');
      return;
    }

    const success = await register({
      ...formData,
      username: formData.username.trim(),
      fullName: formData.fullName.trim(),
      email: formData.email.trim(),
      phone: formData.phone.trim(),
      otpCode: formData.otpCode.trim(),
    });

    if (success) {
      setSuccessMsg('Đăng ký thành công! Đang chuyển đến trang đăng nhập...');
      setTimeout(() => {
        navigate('/login');
      }, 1500);
    }
  };

  const displayError = localError || error;
  const inputBaseClass =
    'w-full pl-9 pr-3 py-2.5 bg-stay-bg border border-stay-border rounded-lg text-sm text-stay-text placeholder:text-stay-text-muted focus:outline-none focus:ring-2 focus:ring-stay-primary focus:border-transparent transition-all';

  return (
    <div className="space-y-5">
      <div className="text-center space-y-1.5">
        <h2 className="text-xl font-bold text-stay-text">Đăng Ký Tài Khoản</h2>
      </div>

      {displayError && (
        <div className="p-3 bg-rose-500/10 border border-rose-500/20 rounded-xl flex items-center gap-2.5 text-sm text-rose-600 dark:text-rose-400">
          <AlertCircle className="w-4 h-4 shrink-0 text-rose-500" />
          <span>{displayError}</span>
        </div>
      )}

      {otpInfoMsg && !displayError && (
        <div className="p-3 bg-sky-500/10 border border-sky-500/20 rounded-xl flex items-center gap-2.5 text-sm text-sky-600 dark:text-sky-400">
          <Mail className="w-4 h-4 shrink-0 text-sky-500" />
          <span>{otpInfoMsg}</span>
        </div>
      )}

      {successMsg && (
        <div className="p-3 bg-emerald-500/10 border border-emerald-500/20 rounded-xl flex items-center gap-2.5 text-sm text-emerald-600 dark:text-emerald-400">
          <CheckCircle2 className="w-4 h-4 shrink-0 text-emerald-500" />
          <span>{successMsg}</span>
        </div>
      )}

      <form onSubmit={handleSubmit} className="space-y-4">
        {/* Vai trò tham gia */}
        <div>
          <label className="block text-sm font-semibold text-stay-text mb-1.5">
            Bạn tham gia với vai trò
          </label>
          <div className="grid grid-cols-2 gap-2">
            {ROLE_OPTIONS.map((option) => {
              const isSelected = formData.role === option.value;
              return (
                <button
                  key={option.value}
                  type="button"
                  onClick={() => handleRoleSelect(option.value)}
                  className={`py-2.5 px-3 rounded-lg border text-sm font-medium transition-colors cursor-pointer ${isSelected
                    ? 'bg-stay-primary text-white border-stay-primary'
                    : 'bg-stay-bg text-stay-text-secondary border-stay-border hover:text-stay-text'
                    }`}
                >
                  {option.label}
                </button>
              );
            })}
          </div>
        </div>

        {/* Họ tên & Tên đăng nhập */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <div>
            <label className="block text-sm font-semibold text-stay-text mb-1.5">
              Họ và tên
            </label>
            <div className="relative">
              <div className="absolute inset-y-0 left-0 pl-3 flex items-center pointer-events-none text-stay-text-muted">
                <User className="w-4 h-4" />
              </div>
              <input
                type="text"
                name="fullName"
                required
                value={formData.fullName}
                onChange={handleChange}
                placeholder="Nguyễn Văn A"
                className={inputBaseClass}
              />
            </div>
          </div>

          <div>
            <label className="block text-sm font-semibold text-stay-text mb-1.5">
              Tên đăng nhập
            </label>
            <div className="relative">
              <div className="absolute inset-y-0 left-0 pl-3 flex items-center pointer-events-none text-stay-text-muted">
                <User className="w-4 h-4" />
              </div>
              <input
                type="text"
                name="username"
                required
                value={formData.username}
                onChange={handleChange}
                placeholder="nguyenvana"
                className={inputBaseClass}
              />
            </div>
          </div>
        </div>

        {/* Email + Gửi OTP */}
        <div>
          <label className="block text-sm font-semibold text-stay-text mb-1.5">
            Email xác thực
          </label>
          <div className="flex gap-2">
            <div className="relative flex-1">
              <div className="absolute inset-y-0 left-0 pl-3 flex items-center pointer-events-none text-stay-text-muted">
                <Mail className="w-4 h-4" />
              </div>
              <input
                type="email"
                name="email"
                required
                value={formData.email}
                onChange={handleChange}
                placeholder="vana@gmail.com"
                className={inputBaseClass}
              />
            </div>
            <button
              type="button"
              disabled={isSendingOtp || countdown > 0 || !formData.email}
              onClick={handleSendOtp}
              className="px-3.5 py-2.5 rounded-lg bg-stay-primary text-white text-sm font-medium hover:opacity-95 disabled:opacity-50 disabled:cursor-not-allowed whitespace-nowrap cursor-pointer transition-opacity"
            >
              {isSendingOtp ? 'Đang gửi...' : countdown > 0 ? `${countdown}s` : 'Gửi mã OTP'}
            </button>
          </div>
        </div>

        {/* Mã OTP & Số điện thoại */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <div>
            <label className="block text-sm font-semibold text-stay-text mb-1.5">
              Mã OTP
            </label>
            <div className="relative">
              <div className="absolute inset-y-0 left-0 pl-3 flex items-center pointer-events-none text-stay-text-muted">
                <KeyRound className="w-4 h-4" />
              </div>
              <input
                type="text"
                name="otpCode"
                required
                maxLength={6}
                value={formData.otpCode}
                onChange={handleChange}
                placeholder="123456"
                className={inputBaseClass}
              />
            </div>
          </div>

          <div>
            <label className="block text-sm font-semibold text-stay-text mb-1.5">
              Số điện thoại
            </label>
            <div className="relative">
              <div className="absolute inset-y-0 left-0 pl-3 flex items-center pointer-events-none text-stay-text-muted">
                <Phone className="w-4 h-4" />
              </div>
              <input
                type="tel"
                name="phone"
                value={formData.phone}
                onChange={handleChange}
                placeholder="0912345678"
                className={inputBaseClass}
              />
            </div>
          </div>
        </div>

        {/* Mật khẩu */}
        <div>
          <label className="block text-sm font-semibold text-stay-text mb-1.5">
            Mật khẩu
          </label>
          <div className="relative">
            <div className="absolute inset-y-0 left-0 pl-3 flex items-center pointer-events-none text-stay-text-muted">
              <Lock className="w-4 h-4" />
            </div>
            <input
              type={showPassword ? 'text' : 'password'}
              name="password"
              required
              value={formData.password}
              onChange={handleChange}
              placeholder="••••••••"
              className="w-full pl-9 pr-10 py-2.5 bg-stay-bg border border-stay-border rounded-lg text-sm text-stay-text placeholder:text-stay-text-muted focus:outline-none focus:ring-2 focus:ring-stay-primary focus:border-transparent transition-all"
            />
            <button
              type="button"
              onClick={() => setShowPassword((prev) => !prev)}
              className="absolute inset-y-0 right-0 pr-3 flex items-center text-stay-text-muted hover:text-stay-text transition-colors cursor-pointer"
            >
              {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
            </button>
          </div>
        </div>

        <button
          type="submit"
          disabled={isLoading}
          className="w-full py-2.5 bg-stay-primary hover:opacity-95 text-white text-sm font-semibold rounded-lg transition-opacity flex items-center justify-center gap-2 disabled:opacity-50 disabled:cursor-not-allowed cursor-pointer"
        >
          {isLoading ? (
            <div className="w-4 h-4 border-2 border-white border-t-transparent rounded-full animate-spin" />
          ) : (
            <>
              <span>Đăng Ký Tài Khoản</span>
              <ArrowRight className="w-4 h-4" />
            </>
          )}
        </button>
      </form>

      <div className="pt-2 border-t border-stay-border text-center text-sm text-stay-text-secondary">
        Đã có tài khoản?{' '}
        <Link to="/login" className="text-stay-primary font-semibold hover:underline">
          Đăng nhập ngay
        </Link>
      </div>
    </div>
  );
};

export default RegisterPage;
