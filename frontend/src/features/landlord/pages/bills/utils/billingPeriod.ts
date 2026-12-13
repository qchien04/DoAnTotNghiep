import dayjs, { type Dayjs } from 'dayjs';

/** Chuyển chuỗi kỳ cước "MM/YYYY" sang Dayjs để bind cho MonthPicker. */
export const parseBillingPeriod = (val?: string): Dayjs | null => {
  if (!val || val === 'ALL') return null;
  const [m, y] = val.split('/');
  if (!m || !y) return null;
  const d = dayjs(`${y}-${m.padStart(2, '0')}-01`);
  return d.isValid() ? d : null;
};

/** Chuẩn hóa giá trị từ MonthPicker sang chuỗi "MM/YYYY". */
export const formatBillingPeriod = (
  date: Dayjs | Dayjs[] | null | undefined,
  fallback = ''
): string => {
  const target = Array.isArray(date) ? date[0] : date;
  if (!target || !target.isValid()) return fallback;
  return target.format('MM/YYYY');
};
