import React from 'react';
import { Minus, Plus } from 'lucide-react';

export const ChipGroup: React.FC<{
  value?: string;
  onChange?: (v: string) => void;
  options: { value: string; label: string }[];
}> = ({ value, onChange, options }) => (
  <div className="flex flex-wrap gap-2">
    {options.map((opt) => (
      <button
        key={opt.value}
        type="button"
        onClick={() => onChange?.(opt.value)}
        className={`h-9 px-3 rounded-lg text-[13px] font-medium border whitespace-nowrap transition-colors cursor-pointer ${
          value === opt.value
            ? 'border-stay-primary text-stay-primary bg-stay-card-bg'
            : 'border-stay-border text-stay-text-secondary bg-stay-card-bg hover:border-stay-primary/50 hover:text-stay-text'
        }`}
      >
        {opt.label}
      </button>
    ))}
  </div>
);

export const Stepper: React.FC<{
  value?: number;
  onChange?: (v: number) => void;
  min: number;
  max: number;
}> = ({ value = 1, onChange, min, max }) => (
  <div className="inline-flex h-10 items-center rounded-lg border border-stay-border bg-stay-card-bg">
    <button
      type="button"
      disabled={value <= min}
      onClick={() => onChange?.(Math.max(min, value - 1))}
      className="w-10 h-full flex items-center justify-center text-stay-text-secondary hover:text-stay-text disabled:opacity-30 disabled:cursor-not-allowed cursor-pointer"
    >
      <Minus className="w-3.5 h-3.5" />
    </button>
    <span className="min-w-11 h-full px-2 flex items-center justify-center text-[14px] font-semibold text-stay-text tabular-nums border-x border-stay-border-subtle">
      {value}
    </span>
    <button
      type="button"
      disabled={value >= max}
      onClick={() => onChange?.(Math.min(max, value + 1))}
      className="w-10 h-full flex items-center justify-center text-stay-text-secondary hover:text-stay-text disabled:opacity-30 disabled:cursor-not-allowed cursor-pointer"
    >
      <Plus className="w-3.5 h-3.5" />
    </button>
  </div>
);
