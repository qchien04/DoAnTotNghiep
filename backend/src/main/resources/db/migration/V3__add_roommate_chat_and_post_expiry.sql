-- =============================================================================
-- Migration V3: Bổ sung thời hạn hiển thị tin đăng ở ghép và bảng tin nhắn nhóm
-- =============================================================================

-- 1. Bổ sung cột expires_at và is_auto_approve cho bảng roommate_posts
ALTER TABLE roommate_posts 
ADD COLUMN IF NOT EXISTS expires_at TIMESTAMP WITH TIME ZONE DEFAULT (CURRENT_TIMESTAMP + INTERVAL '30 days');

ALTER TABLE roommate_posts 
ADD COLUMN IF NOT EXISTS is_auto_approve BOOLEAN DEFAULT FALSE;


ALTER TABLE roommate_posts
    ADD COLUMN IF NOT EXISTS service_details TEXT;

-- Cập nhật các bản ghi cũ nếu chưa có expires_at
UPDATE roommate_posts 
SET expires_at = CURRENT_TIMESTAMP + INTERVAL '30 days' 
WHERE expires_at IS NULL;

-- 2. Tạo bảng roommate_chat_messages lưu tin nhắn trao đổi trong nhóm ở ghép
CREATE TABLE IF NOT EXISTS roommate_chat_messages (
    id BIGSERIAL PRIMARY KEY,
    post_id BIGINT NOT NULL,
    sender_id BIGINT NOT NULL,
    content TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_rcm_post FOREIGN KEY (post_id) REFERENCES roommate_posts (id) ON DELETE CASCADE,
    CONSTRAINT fk_rcm_sender FOREIGN KEY (sender_id) REFERENCES users (id) ON DELETE CASCADE
);

-- 3. Tạo các chỉ mục tối ưu hiệu năng truy vấn
CREATE INDEX IF NOT EXISTS idx_roommate_posts_expires_at ON roommate_posts (expires_at);
CREATE INDEX IF NOT EXISTS idx_rcm_post_id ON roommate_chat_messages (post_id);
CREATE INDEX IF NOT EXISTS idx_rcm_sender_id ON roommate_chat_messages (sender_id);
