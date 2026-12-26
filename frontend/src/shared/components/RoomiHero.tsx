import React from 'react';
import { RoomiSearchBar, SearchFilters } from './RoomiSearchBar';

interface RoomiHeroProps {
  onSearch?: (filters: SearchFilters) => void;
  className?: string;
}

export const RoomiHero: React.FC<RoomiHeroProps> = ({
  onSearch,
  className = '',
}) => {
  return (
    <section className={`bg-stay-bg pt-10 pb-12 ${className}`}>
      <div className="max-w-5xl mx-auto px-4 sm:px-6 lg:px-8 space-y-8">
        <div className="text-center max-w-2xl mx-auto space-y-3">
          <h1 className="text-3xl sm:text-4xl lg:text-5xl font-bold text-stay-text tracking-tight leading-tight">
            Chốn An Cư – <span className="text-stay-primary">Bạn Cùng Gu</span>
          </h1>

          <p className="text-base text-stay-text-secondary leading-relaxed">
            Tìm phòng trọ minh bạch và kết nối người ở ghép phù hợp thói quen sinh hoạt.
          </p>
        </div>

        <RoomiSearchBar onSearch={onSearch} />
      </div>
    </section>
  );
};
