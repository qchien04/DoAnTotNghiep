package com.doan.core.business.service;

import com.doan.core.business.dto.file.FileUploadResponse;
import com.doan.core.business.dto.storage.StoredFileInfo;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface FileStorageService {

    /**
     * Tải lên 1 tệp tin công khai (ảnh phòng, avatar...)
     * @param file tệp tải lên
     * @param subFolder thư mục con phân loại (ví dụ: "rooms", "avatars", "complaints")
     * @return FileUploadResponse chứa đường dẫn URL
     */
    FileUploadResponse storeFile(MultipartFile file, String subFolder);

    /**
     * Tải lên nhiều tệp tin công khai cùng lúc
     * @param files danh sách tệp
     * @param subFolder thư mục con
     * @return danh sách FileUploadResponse
     */
    List<FileUploadResponse> storeMultipleFiles(List<MultipartFile> files, String subFolder);

    /**
     * Lưu tệp tin vào vùng lưu trữ riêng tư an toàn (tránh truy cập trực tiếp qua URL tĩnh).
     */
    StoredFileInfo storeSecureFile(MultipartFile file, String subFolder);

    /**
     * Đọc tệp tin từ vùng lưu trữ riêng tư an toàn.
     */
    Resource loadSecureFileAsResource(String storagePath);
}
