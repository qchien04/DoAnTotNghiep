-- =============================================================================
-- Migration V4: Bổ sung bảng roommate_post_images lưu danh sách ảnh bài đăng ở ghép
-- Dành cho trường hợp phòng chưa có trên sàn (phòng tự do ngoài sàn) hoặc ảnh đính kèm
-- =============================================================================

CREATE TABLE IF NOT EXISTS roommate_post_images (
    id BIGSERIAL PRIMARY KEY,
    post_id BIGINT NOT NULL,
    image_url VARCHAR(500) NOT NULL,
    display_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_post_images_post FOREIGN KEY (post_id) REFERENCES roommate_posts (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_post_images_post_id ON roommate_post_images (post_id);
