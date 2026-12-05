import apiClient from './api';

export interface FileUploadResponse {
  url: string;
  fileName: string;
  originalFileName: string;
  size: number;
  contentType: string;
}

export const fileService = {
  /**
   * Tải lên 1 tệp tin / hình ảnh
   */
  uploadImage: async (file: File, folder: string = 'rooms'): Promise<string> => {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('folder', folder);

    const res = await apiClient.post<FileUploadResponse>(
      '/api/v1/files/upload',
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    );

    return res.data?.url || '';
  },

  /**
   * Tải lên nhiều tệp tin cùng lúc và trả về đầy đủ metadata
   */
  uploadMultipleFiles: async (files: File[], folder: string = 'rooms'): Promise<FileUploadResponse[]> => {
    if (!files || files.length === 0) return [];

    const formData = new FormData();
    files.forEach((file) => {
      formData.append('files', file);
    });
    formData.append('folder', folder);

    const res = await apiClient.post<FileUploadResponse[]>(
      '/api/v1/files/upload-multiple',
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    );

    return (res.data || []).filter((item) => Boolean(item?.url));
  },

  /**
   * Tải lên nhiều tệp tin / hình ảnh cùng lúc
   */
  uploadMultipleImages: async (files: File[], folder: string = 'rooms'): Promise<string[]> => {
    const list = await fileService.uploadMultipleFiles(files, folder);
    return list.map((item) => item.url).filter(Boolean);
  },
};
