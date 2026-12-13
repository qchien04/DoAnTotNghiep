package com.doan.core.business.service.impl;

import com.doan.core.business.dto.file.FileUploadResponse;
import com.doan.core.business.dto.storage.StoredFileInfo;
import com.doan.core.business.service.FileStorageService;
import com.doan.core.common.exception.BaseException;
import com.doan.core.common.exception.ErrorCode;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.*;

@Slf4j
@Service
public class FileStorageServiceImpl implements FileStorageService {

    private static final long MAX_FILE_SIZE = 15L * 1024L * 1024L; // 15MB
    private static final long MAX_SECURE_FILE_SIZE = 50L * 1024L * 1024L; // 50MB
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif", "svg", "pdf");
    private static final Set<String> ALLOWED_SECURE_EXTENSIONS = Set.of(
            "jpg", "jpeg", "png", "webp", "webm", "mp4", "mov", "avi", "mkv", "bin"
    );

    @Value("${app.upload.dir:./uploads}")
    private String uploadDir;

    @Value("${app.storage.secure-dir:uploads/secure}")
    private String baseSecureDir;

    private Path baseSecurePath;

    @PostConstruct
    public void init() {
        try {
            this.baseSecurePath = Paths.get(baseSecureDir).toAbsolutePath().normalize();
            Files.createDirectories(this.baseSecurePath);
            log.info("Khởi tạo vùng lưu trữ tệp tin an toàn (Private Secure Storage): {}", this.baseSecurePath);
        } catch (IOException e) {
            log.error("Không thể khởi tạo thư mục lưu trữ an toàn: {}", baseSecureDir, e);
            throw new BaseException(ErrorCode.FILE_STORAGE_ERROR, "Không thể khởi tạo vùng lưu trữ an toàn");
        }
    }

    @Override
    public FileUploadResponse storeFile(MultipartFile file, String subFolder) {
        if (file == null || file.isEmpty()) {
            throw new BaseException(ErrorCode.FILE_EMPTY);
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BaseException(ErrorCode.FILE_TOO_LARGE);
        }

        String originalFilename = StringUtils.cleanPath(Objects.requireNonNullElse(file.getOriginalFilename(), "file"));
        String extension = getFileExtension(originalFilename).toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BaseException(ErrorCode.FILE_TYPE_INVALID);
        }

        String safeSubFolder = (subFolder != null && !subFolder.isBlank())
                ? subFolder.replaceAll("[^a-zA-Z0-9_-]", "")
                : "general";

        try {
            Path targetFolder = Paths.get(uploadDir, safeSubFolder).toAbsolutePath().normalize();
            Files.createDirectories(targetFolder);

            String uniqueFileName = UUID.randomUUID() + "_" + System.currentTimeMillis() + "." + extension;
            Path targetFile = targetFolder.resolve(uniqueFileName);

            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetFile, StandardCopyOption.REPLACE_EXISTING);
            }

            String accessUrl = "/uploads/" + safeSubFolder + "/" + uniqueFileName;
            log.info("Uploaded file successfully: {} -> {}", originalFilename, accessUrl);

            return FileUploadResponse.builder()
                    .url(accessUrl)
                    .fileName(uniqueFileName)
                    .originalFileName(originalFilename)
                    .size(file.getSize())
                    .contentType(file.getContentType())
                    .build();

        } catch (IOException ex) {
            log.error("Failed to store file: {}", originalFilename, ex);
            throw new BaseException(ErrorCode.FILE_UPLOAD_FAILED);
        }
    }

    @Override
    public List<FileUploadResponse> storeMultipleFiles(List<MultipartFile> files, String subFolder) {
        if (files == null || files.isEmpty()) {
            throw new BaseException(ErrorCode.FILE_EMPTY);
        }

        List<FileUploadResponse> results = new ArrayList<>();
        for (MultipartFile file : files) {
            if (file != null && !file.isEmpty()) {
                results.add(storeFile(file, subFolder));
            }
        }
        return results;
    }

    @Override
    public StoredFileInfo storeSecureFile(MultipartFile file, String subFolder) {
        if (file == null || file.isEmpty()) {
            throw new BaseException(ErrorCode.FILE_EMPTY);
        }
        if (file.getSize() > MAX_SECURE_FILE_SIZE) {
            throw new BaseException(ErrorCode.FILE_SIZE_EXCEEDED, "Kích thước tệp vượt quá 50MB");
        }

        String originalFilename = StringUtils.cleanPath(
                file.getOriginalFilename() != null ? file.getOriginalFilename() : "file.jpg"
        );
        if (originalFilename.contains("..") || originalFilename.contains("/") || originalFilename.contains("\\")) {
            throw new BaseException(ErrorCode.INVALID_FILE_TYPE, "Tên tệp tin không hợp lệ");
        }

        String extension = getFileExtension(originalFilename).toLowerCase();
        if (extension.isEmpty() || !ALLOWED_SECURE_EXTENSIONS.contains(extension)) {
            throw new BaseException(
                    ErrorCode.INVALID_FILE_TYPE,
                    "Định dạng tệp không được hỗ trợ. Vui lòng tải ảnh (JPG, PNG, WEBP) hoặc video xác thực (WEBM, MP4, MOV)"
            );
        }

        String fileKey = UUID.randomUUID().toString();
        String storedFilename = fileKey + "." + extension;
        String contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";

        try {
            Path targetFolder = this.baseSecurePath;
            if (StringUtils.hasText(subFolder)) {
                String cleanSubFolder = StringUtils.cleanPath(subFolder);
                if (cleanSubFolder.contains("..")) {
                    throw new BaseException(ErrorCode.FILE_STORAGE_ERROR, "Thư mục phụ không hợp lệ");
                }
                targetFolder = this.baseSecurePath.resolve(cleanSubFolder).normalize();
            }

            if (!targetFolder.startsWith(this.baseSecurePath)) {
                throw new BaseException(ErrorCode.FILE_STORAGE_ERROR, "Cảnh báo bảo mật: Đường dẫn tệp vi phạm vùng an toàn");
            }
            Files.createDirectories(targetFolder);

            Path destinationPath = targetFolder.resolve(storedFilename).normalize();
            if (!destinationPath.startsWith(this.baseSecurePath)) {
                throw new BaseException(ErrorCode.FILE_STORAGE_ERROR, "Cảnh báo bảo mật: Đường dẫn đích vi phạm vùng an toàn");
            }

            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, destinationPath, StandardCopyOption.REPLACE_EXISTING);
            }

            String relativeStoragePath = this.baseSecurePath.relativize(destinationPath).toString().replace("\\", "/");
            return StoredFileInfo.builder()
                    .fileKey(fileKey)
                    .originalFilename(originalFilename)
                    .storedFilename(storedFilename)
                    .storagePath(relativeStoragePath)
                    .contentType(contentType)
                    .fileSize(file.getSize())
                    .build();
        } catch (IOException e) {
            log.error("Lỗi khi lưu trữ tệp an toàn: {}", originalFilename, e);
            throw new BaseException(ErrorCode.FILE_STORAGE_ERROR, "Không thể lưu trữ tệp tin trên máy chủ");
        }
    }

    @Override
    public Resource loadSecureFileAsResource(String storagePath) {
        if (!StringUtils.hasText(storagePath)) {
            throw new BaseException(ErrorCode.FILE_NOT_FOUND);
        }

        try {
            Path filePath = this.baseSecurePath.resolve(storagePath).normalize();
            if (!filePath.startsWith(this.baseSecurePath)) {
                log.warn("Cảnh báo truy cập trái phép ngoài vùng lưu trữ: {}", storagePath);
                throw new BaseException(ErrorCode.FILE_NOT_FOUND, "Không tìm thấy tệp tin");
            }

            Resource resource = new UrlResource(filePath.toUri());
            if (resource.exists() && resource.isReadable()) {
                return resource;
            }
            throw new BaseException(ErrorCode.FILE_NOT_FOUND, "Tệp tin không tồn tại hoặc không thể đọc");
        } catch (MalformedURLException e) {
            log.error("URL tệp không hợp lệ: {}", storagePath, e);
            throw new BaseException(ErrorCode.FILE_NOT_FOUND);
        }
    }

    private String getFileExtension(String filename) {
        int dotIndex = filename.lastIndexOf('.');
        if (dotIndex > 0 && dotIndex < filename.length() - 1) {
            return filename.substring(dotIndex + 1);
        }
        return "";
    }
}
