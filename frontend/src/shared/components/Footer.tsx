import React from 'react';
import { Link } from 'react-router-dom';
import { RoomiLogo } from './RoomiLogo';
import { MapPin, Mail, Phone } from 'lucide-react';

export const Footer: React.FC = () => {
  return (
    <footer className="bg-stay-card-bg border-t border-stay-border text-stay-text transition-colors mt-auto">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-10">
        {/* 4 cột cân đối */}
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-8 lg:gap-10">
          {/* Cột 1: Thương hiệu */}
          <div className="space-y-3">
            <Link to="/rooms" className="inline-block">
              <RoomiLogo size="md" />
            </Link>
            <p className="text-sm text-stay-text-secondary leading-relaxed m-0">
              Nền tảng quản lý phòng trọ và kết nối người ở ghép thông minh theo độ tương thích lối sống.
            </p>
          </div>

          {/* Cột 2: Dành cho người thuê */}
          <div>
            <h4 className="text-xs font-bold text-stay-text uppercase tracking-wider mb-3.5 m-0">
              Thuê trọ & Ở ghép
            </h4>
            <ul className="space-y-2.5 text-sm text-stay-text-secondary list-none p-0 m-0">
              <li>
                <Link to="/rooms" className="hover:text-stay-primary transition-colors">
                  Tìm phòng trọ
                </Link>
              </li>
              <li>
                <Link to="/roommates" className="hover:text-stay-primary transition-colors">
                  Tìm bạn ở ghép
                </Link>
              </li>
              <li>
                <Link to="/tenant/create-post" className="hover:text-stay-primary transition-colors">
                  Đăng tin tìm bạn
                </Link>
              </li>
              <li>
                <Link to="/profile" className="hover:text-stay-primary transition-colors">
                  Khảo sát sinh hoạt
                </Link>
              </li>
            </ul>
          </div>

          {/* Cột 3: Dành cho chủ trọ */}
          <div>
            <h4 className="text-xs font-bold text-stay-text uppercase tracking-wider mb-3.5 m-0">
              Dành cho Chủ trọ
            </h4>
            <ul className="space-y-2.5 text-sm text-stay-text-secondary list-none p-0 m-0">
              <li>
                <Link to="/landlord/buildings" className="hover:text-stay-primary transition-colors">
                  Quản lý tòa nhà
                </Link>
              </li>
              <li>
                <Link to="/landlord/rooms" className="hover:text-stay-primary transition-colors">
                  Quản lý phòng trọ
                </Link>
              </li>
              <li>
                <Link to="/landlord/contracts" className="hover:text-stay-primary transition-colors">
                  Hợp đồng khách thuê
                </Link>
              </li>
              <li>
                <Link to="/landlord/bills" className="hover:text-stay-primary transition-colors">
                  Chốt số & Hóa đơn
                </Link>
              </li>
            </ul>
          </div>

          {/* Cột 4: Hỗ trợ & Liên hệ */}
          <div>
            <h4 className="text-xs font-bold text-stay-text uppercase tracking-wider mb-3.5 m-0">
              Liên hệ & Hỗ trợ
            </h4>
            <ul className="space-y-2.5 text-sm text-stay-text-secondary list-none p-0 m-0">
              <li className="flex items-center gap-2">
                <Phone className="w-3.5 h-3.5 text-stay-primary shrink-0" />
                <span>1900 8888 (8:00 - 21:00)</span>
              </li>
              <li className="flex items-center gap-2">
                <Mail className="w-3.5 h-3.5 text-stay-primary shrink-0" />
                <span>hotro@roomi.vn</span>
              </li>
              <li className="flex items-center gap-2">
                <MapPin className="w-3.5 h-3.5 text-stay-primary shrink-0" />
                <span>Hà Nội, Việt Nam</span>
              </li>
            </ul>
          </div>
        </div>

        {/* Thanh bản quyền dưới cùng */}
        <div className="mt-8 pt-6 border-t border-stay-border flex flex-col sm:flex-row items-center justify-between gap-3 text-xs text-stay-text-muted">
          <p className="m-0">
            © 2026 Roomi. Nền tảng quản lý phòng trọ & kết nối ở ghép thông minh.
          </p>
          <div className="flex items-center gap-4">
            <span className="hover:text-stay-text transition-colors cursor-pointer">Điều khoản</span>
            <span>•</span>
            <span className="hover:text-stay-text transition-colors cursor-pointer">Bảo mật</span>
            <span>•</span>
            <span className="hover:text-stay-text transition-colors cursor-pointer">Hỗ trợ</span>
          </div>
        </div>
      </div>
    </footer>
  );
};

export default Footer;
