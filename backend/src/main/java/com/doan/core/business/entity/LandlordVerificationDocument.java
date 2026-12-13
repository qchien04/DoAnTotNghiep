package com.doan.core.business.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * Tệp tin tài liệu hình ảnh minh chứng quyền chủ trọ (lưu bảo mật trong vùng an toàn)
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "landlord_verification_documents")
public class LandlordVerificationDocument extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "verification_id", nullable = false)
    private LandlordVerification verification;

    @Column(name = "file_key", nullable = false, unique = true, length = 100)
    private String fileKey;

    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    @Column(name = "stored_filename", nullable = false, length = 255)
    private String storedFilename;

    @Column(name = "storage_path", nullable = false, length = 500)
    private String storagePath;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "file_size", nullable = false)
    private Long fileSize;
}

