/**
 * Định dạng phản hồi lỗi chuẩn đồng bộ với ErrorResponse từ Backend
 */
export interface ErrorResponse {
  code: string;
  message: string;
  errorDesc?: string;
  errors?: Record<string, string>;
  timestamp: string;
}

/**
 * Định dạng phân trang chuẩn PageResponse
 */
export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface PagingParams {
  page?: number;
  size?: number;
  sortBy?: string;
  sortDirection?: 'asc' | 'desc';
}
