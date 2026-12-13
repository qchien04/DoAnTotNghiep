-- =============================================================================
-- HỆ THỐNG QUẢN LÝ NHÀ TRỌ & TÌM NGƯỜI Ở GHÉP (ROOMI)
-- SINGLE SOURCE OF TRUTH: SCHEMA DDL + INDEXES + SEED DATA + SEQUENCES
-- Đồng bộ 100% với JPA Entities & Java Enums (PostgreSQL 14+)
-- =============================================================================

-- =============================================================================
-- PHẦN 1: DỌN DẸP BẢNG CŨ (BAO GỒM CẢ CÁC BẢNG LEGACY KHÔNG CÒN DÙNG)
-- =============================================================================
DROP TABLE IF EXISTS roommate_application_lifestyle_answers CASCADE;
DROP TABLE IF EXISTS roommate_post_lifestyle_answers CASCADE;
DROP TABLE IF EXISTS user_lifestyle_answers CASCADE;
DROP TABLE IF EXISTS lifestyle_options CASCADE;
DROP TABLE IF EXISTS lifestyle_questions CASCADE;
DROP TABLE IF EXISTS amenities CASCADE;

DROP TABLE IF EXISTS roommate_chat_messages CASCADE;
DROP TABLE IF EXISTS chat_messages CASCADE;
DROP TABLE IF EXISTS conversation_participants CASCADE;
DROP TABLE IF EXISTS conversations CASCADE;
DROP TABLE IF EXISTS roommate_applications CASCADE;
DROP TABLE IF EXISTS roommate_post_images CASCADE;
DROP TABLE IF EXISTS roommate_posts CASCADE;
DROP TABLE IF EXISTS reports CASCADE;
DROP TABLE IF EXISTS landlord_verification_documents CASCADE;
DROP TABLE IF EXISTS landlord_verifications CASCADE;
DROP TABLE IF EXISTS kyc_documents CASCADE;
DROP TABLE IF EXISTS notifications CASCADE;
DROP TABLE IF EXISTS complaints CASCADE;
DROP TABLE IF EXISTS invoice_items CASCADE;
DROP TABLE IF EXISTS invoices CASCADE;
DROP TABLE IF EXISTS tenant_link_invitations CASCADE;
DROP TABLE IF EXISTS contract_services CASCADE;
DROP TABLE IF EXISTS contract_tenants CASCADE;
DROP TABLE IF EXISTS contracts CASCADE;
DROP TABLE IF EXISTS tenants CASCADE;
DROP TABLE IF EXISTS room_services CASCADE;
DROP TABLE IF EXISTS services CASCADE;
DROP TABLE IF EXISTS room_audit_logs CASCADE;
DROP TABLE IF EXISTS room_images CASCADE;
DROP TABLE IF EXISTS rooms CASCADE;
DROP TABLE IF EXISTS buildings CASCADE;
DROP TABLE IF EXISTS refresh_tokens CASCADE;
DROP TABLE IF EXISTS users CASCADE;

-- =============================================================================
-- PHẦN 2: ĐỊNH NGHĨA TOÀN BỘ 24 BẢNG CHUẨN HÓA
-- =============================================================================

-- 1. Người dùng hệ thống (Admin, Landlord, Tenant)
CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    phone VARCHAR(20) UNIQUE,
    avatar_url VARCHAR(500),
    id_card_number VARCHAR(30) CONSTRAINT uq_users_id_card_number UNIQUE,
    date_of_birth DATE,
    gender VARCHAR(20) CHECK (gender IS NULL OR gender IN ('MALE', 'FEMALE', 'OTHER')),
    gender_preference VARCHAR(20) DEFAULT 'ANY' CHECK (gender_preference IS NULL OR gender_preference IN ('ANY', 'MALE_ONLY', 'FEMALE_ONLY')),
    smokes BOOLEAN DEFAULT FALSE,
    has_pet BOOLEAN DEFAULT FALSE,
    bio TEXT,
    role VARCHAR(30) NOT NULL DEFAULT 'ROLE_TENANT' CHECK (role IN ('ROLE_ADMIN', 'ROLE_LANDLORD', 'ROLE_TENANT', 'ROLE_USER')),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'LOCKED', 'INACTIVE')),
    locked_reason VARCHAR(255),
    locked_until TIMESTAMP WITH TIME ZONE,
    failed_login_attempts INT NOT NULL DEFAULT 0,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    landlord_verified BOOLEAN NOT NULL DEFAULT FALSE,
    landlord_verification_status VARCHAR(30) NOT NULL DEFAULT 'UNVERIFIED' CHECK (landlord_verification_status IN ('UNVERIFIED', 'PENDING', 'VERIFIED', 'REJECTED')),
    landlord_rejection_reason VARCHAR(500),
    landlord_verified_at TIMESTAMP WITH TIME ZONE,
    landlord_verified_by BIGINT,
    has_bad_warning BOOLEAN NOT NULL DEFAULT FALSE,
    warning_count INT NOT NULL DEFAULT 0,
    warning_note VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- 2. Refresh Token xác thực JWT
CREATE TABLE IF NOT EXISTS refresh_tokens (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    token VARCHAR(255) NOT NULL UNIQUE,
    expiry_date TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

-- 3. Tòa nhà / Khu trọ
CREATE TABLE IF NOT EXISTS buildings (
    id BIGSERIAL PRIMARY KEY,
    landlord_id BIGINT NOT NULL,
    name VARCHAR(150) NOT NULL,
    province_id INT,
    ward_id INT,
    address_detail VARCHAR(255) NOT NULL,
    num_floors INT NOT NULL DEFAULT 1,
    general_rules TEXT,
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_buildings_landlord FOREIGN KEY (landlord_id) REFERENCES users (id) ON DELETE RESTRICT
);

-- 4. Phòng trọ
CREATE TABLE IF NOT EXISTS rooms (
    id BIGSERIAL PRIMARY KEY,
    building_id BIGINT,
    landlord_id BIGINT,
    name VARCHAR(100) NOT NULL,
    province_id INT,
    ward_id INT,
    amenities_mask INT NOT NULL DEFAULT 0,
    address_detail TEXT,
    floor INT NOT NULL DEFAULT 1,
    area NUMERIC(6, 2) NOT NULL CHECK (area > 0),
    listed_price BIGINT NOT NULL CHECK (listed_price > 0),
    standard_deposit BIGINT NOT NULL CHECK (standard_deposit >= 0),
    max_capacity INT NOT NULL DEFAULT 2 CHECK (max_capacity > 0),
    current_occupancy INT NOT NULL DEFAULT 0 CHECK (current_occupancy >= 0),
    furnishing_level VARCHAR(50) DEFAULT 'BASIC',
    description TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'AVAILABLE' CHECK (status IN ('AVAILABLE', 'OCCUPIED', 'STOPPED')),
    cover_image_url VARCHAR(500),
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    is_public BOOLEAN NOT NULL DEFAULT TRUE,
    risk_score INT NOT NULL DEFAULT 0,
    risk_evaluation_details TEXT,
    moderation_status VARCHAR(50) NOT NULL DEFAULT 'APPROVED' CHECK (moderation_status IN ('APPROVED', 'PENDING_REVIEW', 'REJECTED', 'LOCKED_STOLEN_IMAGES')),
    moderation_reason VARCHAR(500),
    moderated_at TIMESTAMP WITH TIME ZONE,
    moderated_by BIGINT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_rooms_building FOREIGN KEY (building_id) REFERENCES buildings (id) ON DELETE RESTRICT,
    CONSTRAINT fk_rooms_landlord FOREIGN KEY (landlord_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_rooms_moderator FOREIGN KEY (moderated_by) REFERENCES users (id) ON DELETE SET NULL
);

-- 5. Ảnh phòng trọ
CREATE TABLE IF NOT EXISTS room_images (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT NOT NULL,
    image_url VARCHAR(500) NOT NULL,
    display_order INT NOT NULL DEFAULT 0,
    image_hash VARCHAR(64),
    storage_path VARCHAR(500),
    file_key VARCHAR(100),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_room_images_room FOREIGN KEY (room_id) REFERENCES rooms (id) ON DELETE CASCADE
);

-- 6. Nhật ký chỉnh sửa & kiểm duyệt phòng trọ
CREATE TABLE IF NOT EXISTS room_audit_logs (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT NOT NULL,
    actor_id BIGINT NOT NULL,
    action VARCHAR(50) NOT NULL,
    old_status VARCHAR(50),
    new_status VARCHAR(50),
    old_moderation_status VARCHAR(50),
    new_moderation_status VARCHAR(50),
    risk_score INT DEFAULT 0,
    reason VARCHAR(500),
    changed_summary TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audit_room FOREIGN KEY (room_id) REFERENCES rooms (id) ON DELETE CASCADE,
    CONSTRAINT fk_audit_actor FOREIGN KEY (actor_id) REFERENCES users (id) ON DELETE RESTRICT
);

-- 7. Dịch vụ tiện ích của chủ trọ
CREATE TABLE IF NOT EXISTS services (
    id BIGSERIAL PRIMARY KEY,
    landlord_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    category VARCHAR(50) NOT NULL,
    unit VARCHAR(30) NOT NULL,
    unit_price BIGINT NOT NULL,
    billing_method VARCHAR(50) NOT NULL CHECK (billing_method IN ('METER_INDEX', 'FIXED_PER_ROOM', 'FIXED_PER_PERSON', 'FIXED_PER_UNIT')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_services_landlord FOREIGN KEY (landlord_id) REFERENCES users (id) ON DELETE CASCADE
);

-- 8. Bảng trung gian Phòng - Dịch vụ áp dụng
CREATE TABLE IF NOT EXISTS room_services (
    room_id BIGINT NOT NULL,
    service_id BIGINT NOT NULL,
    PRIMARY KEY (room_id, service_id),
    CONSTRAINT fk_room_services_room FOREIGN KEY (room_id) REFERENCES rooms (id) ON DELETE CASCADE,
    CONSTRAINT fk_room_services_service FOREIGN KEY (service_id) REFERENCES services (id) ON DELETE CASCADE
);

-- 9. Khách thuê phòng (hồ sơ khách thuê do chủ trọ quản lý)
CREATE TABLE IF NOT EXISTS tenants (
    id BIGSERIAL PRIMARY KEY,
    landlord_id BIGINT NOT NULL,
    user_id BIGINT,
    full_name VARCHAR(100) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    id_card_number VARCHAR(20) NOT NULL,
    gender VARCHAR(20) CHECK (gender IS NULL OR gender IN ('MALE', 'FEMALE', 'OTHER')),
    date_of_birth DATE,
    hometown VARCHAR(150),
    link_status VARCHAR(30) NOT NULL DEFAULT 'NOT_LINKED' CHECK (link_status IN ('NOT_LINKED', 'PENDING', 'LINKED', 'REJECTED', 'UNLINKED')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_tenants_landlord FOREIGN KEY (landlord_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_tenants_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL
);

-- 10. Hợp đồng thuê phòng (hỗ trợ Clone Versioning & Lịch sử công khai)
CREATE TABLE IF NOT EXISTS contracts (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT NOT NULL,
    landlord_id BIGINT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    rent_price BIGINT NOT NULL CHECK (rent_price >= 0),
    deposit_amount BIGINT NOT NULL CHECK (deposit_amount >= 0),
    payment_cycle_day INT NOT NULL DEFAULT 5,
    deposit_refund_amount BIGINT,
    terminated_at TIMESTAMP WITH TIME ZONE,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE' CONSTRAINT contracts_status_check CHECK (status IN ('ACTIVE', 'SUPERSEDED', 'TERMINATED')),
    root_contract_id BIGINT,
    parent_contract_id BIGINT,
    version INT NOT NULL DEFAULT 1,
    amendment_reason VARCHAR(500),
    terms_and_conditions TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_contracts_dates CHECK (end_date > start_date),
    CONSTRAINT fk_contracts_room FOREIGN KEY (room_id) REFERENCES rooms (id) ON DELETE RESTRICT,
    CONSTRAINT fk_contracts_landlord FOREIGN KEY (landlord_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_contracts_root FOREIGN KEY (root_contract_id) REFERENCES contracts (id) ON DELETE RESTRICT,
    CONSTRAINT fk_contracts_parent FOREIGN KEY (parent_contract_id) REFERENCES contracts (id) ON DELETE SET NULL
);

-- 11. Bảng trung gian Hợp đồng - Khách thuê
CREATE TABLE IF NOT EXISTS contract_tenants (
    id BIGSERIAL PRIMARY KEY,
    contract_id BIGINT NOT NULL,
    tenant_id BIGINT NOT NULL,
    is_representative BOOLEAN NOT NULL DEFAULT FALSE,
    is_resident BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_contract_tenant UNIQUE (contract_id, tenant_id),
    CONSTRAINT fk_ct_contract FOREIGN KEY (contract_id) REFERENCES contracts (id) ON DELETE CASCADE,
    CONSTRAINT fk_ct_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id) ON DELETE CASCADE
);

-- 12. Dịch vụ thỏa thuận áp dụng trong Hợp đồng
CREATE TABLE IF NOT EXISTS contract_services (
    id BIGSERIAL PRIMARY KEY,
    contract_id BIGINT NOT NULL,
    service_id BIGINT,
    service_name VARCHAR(100) NOT NULL,
    unit VARCHAR(30) NOT NULL,
    applied_unit_price BIGINT NOT NULL,
    billing_method VARCHAR(50) NOT NULL CHECK (billing_method IN ('METER_INDEX', 'FIXED_PER_ROOM', 'FIXED_PER_PERSON', 'FIXED_PER_UNIT')),
    last_index INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_contract_services_contract FOREIGN KEY (contract_id) REFERENCES contracts (id) ON DELETE CASCADE,
    CONSTRAINT fk_contract_services_service FOREIGN KEY (service_id) REFERENCES services (id) ON DELETE SET NULL
);

-- 13. Lời mời liên kết tài khoản khách thuê
CREATE TABLE IF NOT EXISTS tenant_link_invitations (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    contract_id BIGINT,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'CANCELLED', 'EXPIRED')),
    reject_reason VARCHAR(255),
    responded_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_tenant_link_inv_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id) ON DELETE CASCADE,
    CONSTRAINT fk_tenant_link_inv_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_tenant_link_inv_contract FOREIGN KEY (contract_id) REFERENCES contracts (id) ON DELETE SET NULL
);

-- 14. Hóa đơn tiền phòng hàng tháng
CREATE TABLE IF NOT EXISTS invoices (
    id BIGSERIAL PRIMARY KEY,
    contract_id BIGINT NOT NULL,
    invoice_type VARCHAR(20) NOT NULL DEFAULT 'MONTHLY' CHECK (invoice_type IN ('MONTHLY', 'TERMINATION')),
    billing_period VARCHAR(20) NOT NULL,
    due_date DATE NOT NULL,
    room_price BIGINT NOT NULL,
    services_amount BIGINT NOT NULL DEFAULT 0,
    total_amount BIGINT NOT NULL,
    paid_amount BIGINT NOT NULL DEFAULT 0,
    deposit_applied BIGINT NOT NULL DEFAULT 0,
    refund_amount BIGINT NOT NULL DEFAULT 0,
    status VARCHAR(30) NOT NULL DEFAULT 'UNPAID' CHECK (status IN ('DRAFT', 'UNPAID', 'PARTIALLY_PAID', 'PAID', 'OVERDUE', 'PENDING_REFUND', 'REFUND', 'CANCELLED')),
    payment_method VARCHAR(30),
    paid_at TIMESTAMP WITH TIME ZONE,
    cancel_reason VARCHAR(255),
    payment_note TEXT,
    note TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_invoices_contract FOREIGN KEY (contract_id) REFERENCES contracts (id) ON DELETE RESTRICT
);

-- 15. Chi tiết khoản mục trong Hóa đơn
CREATE TABLE IF NOT EXISTS invoice_items (
    id BIGSERIAL PRIMARY KEY,
    invoice_id BIGINT NOT NULL,
    contract_service_id BIGINT,
    item_type VARCHAR(20) NOT NULL DEFAULT 'SERVICE' CHECK (item_type IN ('ROOM_RENT', 'SERVICE', 'SURCHARGE', 'DISCOUNT')),
    item_name VARCHAR(100) NOT NULL,
    previous_index INT,
    current_index INT,
    quantity INT NOT NULL DEFAULT 1,
    unit_price BIGINT NOT NULL,
    amount BIGINT NOT NULL,
    note VARCHAR(255),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_invoice_items_invoice FOREIGN KEY (invoice_id) REFERENCES invoices (id) ON DELETE CASCADE,
    CONSTRAINT fk_invoice_items_service FOREIGN KEY (contract_service_id) REFERENCES contract_services (id) ON DELETE SET NULL
);

-- 16. Khiếu nại / Báo hỏng thiết bị phòng trọ
CREATE TABLE IF NOT EXISTS complaints (
    id BIGSERIAL PRIMARY KEY,
    contract_id BIGINT NOT NULL,
    tenant_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    content TEXT NOT NULL,
    incident_type VARCHAR(50) NOT NULL DEFAULT 'OTHER' CHECK (incident_type IN ('ELECTRICITY', 'WATER', 'AIR_CONDITIONER', 'SECURITY', 'OTHER')),
    severity VARCHAR(20) NOT NULL DEFAULT 'MEDIUM' CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
    images TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'PROCESSING', 'RESOLVED', 'REJECTED')),
    resolution_note TEXT,
    resolved_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_complaints_contract FOREIGN KEY (contract_id) REFERENCES contracts (id) ON DELETE CASCADE,
    CONSTRAINT fk_complaints_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id) ON DELETE CASCADE
);

-- 17. Thông báo hệ thống
CREATE TABLE IF NOT EXISTS notifications (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    content TEXT NOT NULL,
    notification_type VARCHAR(50) NOT NULL CHECK (notification_type IN ('INVOICE', 'CONTRACT', 'COMPLAINT', 'ROOMMATE', 'ROOM_LINK', 'SYSTEM')),
    related_entity_type VARCHAR(50),
    related_entity_id BIGINT,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

-- 18. Hồ sơ xác minh quyền chủ trọ
CREATE TABLE IF NOT EXISTS landlord_verifications (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    verification_type VARCHAR(50) NOT NULL CHECK (verification_type IN ('OWNERSHIP_CERTIFICATE', 'AUTHORIZATION_CONTRACT')),
    property_address VARCHAR(255),
    document_number VARCHAR(100),
    notes TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('UNVERIFIED', 'PENDING', 'VERIFIED', 'REJECTED')),
    rejection_reason VARCHAR(500),
    verified_at TIMESTAMP WITH TIME ZONE,
    verified_by BIGINT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_landlord_verifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_landlord_verifications_verifier FOREIGN KEY (verified_by) REFERENCES users (id) ON DELETE SET NULL
);

-- 19. Tệp minh chứng xác minh chủ trọ
CREATE TABLE IF NOT EXISTS landlord_verification_documents (
    id BIGSERIAL PRIMARY KEY,
    verification_id BIGINT NOT NULL,
    file_key VARCHAR(100) NOT NULL UNIQUE,
    original_filename VARCHAR(255) NOT NULL,
    stored_filename VARCHAR(255) NOT NULL,
    storage_path VARCHAR(500) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_landlord_verification_docs_ver FOREIGN KEY (verification_id) REFERENCES landlord_verifications (id) ON DELETE CASCADE
);

-- 20. Tin đăng tìm bạn ở ghép
CREATE TABLE IF NOT EXISTS roommate_posts (
    id BIGSERIAL PRIMARY KEY,
    author_id BIGINT NOT NULL,
    room_id BIGINT,
    title VARCHAR(250) NOT NULL,
    description TEXT,
    post_type VARCHAR(30) NOT NULL DEFAULT 'SEARCHING_ROOM' CHECK (post_type IN ('HAS_ROOM', 'SEARCHING_ROOM')),
    area_name VARCHAR(250),
    district VARCHAR(100),
    city VARCHAR(100) DEFAULT 'Hà Nội',
    share_price NUMERIC(12, 2) NOT NULL,
    total_room_price NUMERIC(12, 2),
    needed_roommates INT NOT NULL DEFAULT 1,
    current_roommates INT NOT NULL DEFAULT 1,
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    radius_km DOUBLE PRECISION,
    gender_preference VARCHAR(20) DEFAULT 'ANY' CHECK (gender_preference IS NULL OR gender_preference IN ('ANY', 'MALE_ONLY', 'FEMALE_ONLY')),
    is_no_smoking BOOLEAN DEFAULT TRUE,
    is_pet_friendly BOOLEAN DEFAULT FALSE,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'COMPLETED', 'CLOSED')),
    is_auto_approve BOOLEAN DEFAULT FALSE,
    service_details TEXT,
    expires_at TIMESTAMP WITH TIME ZONE DEFAULT (CURRENT_TIMESTAMP + INTERVAL '30 days'),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_roommate_posts_author FOREIGN KEY (author_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_roommate_posts_room FOREIGN KEY (room_id) REFERENCES rooms (id) ON DELETE SET NULL
);

-- 21. Ảnh đính kèm tin đăng ở ghép
CREATE TABLE IF NOT EXISTS roommate_post_images (
    id BIGSERIAL PRIMARY KEY,
    post_id BIGINT NOT NULL,
    image_url VARCHAR(500) NOT NULL,
    display_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_post_images_post FOREIGN KEY (post_id) REFERENCES roommate_posts (id) ON DELETE CASCADE
);

-- 22. Đơn ứng tuyển tham gia nhóm ở ghép
CREATE TABLE IF NOT EXISTS roommate_applications (
    id BIGSERIAL PRIMARY KEY,
    post_id BIGINT NOT NULL,
    applicant_id BIGINT NOT NULL,
    intro_message TEXT,
    gender VARCHAR(20) CHECK (gender IS NULL OR gender IN ('MALE', 'FEMALE', 'OTHER')),
    is_smoking BOOLEAN DEFAULT FALSE,
    is_pet BOOLEAN DEFAULT FALSE,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    reject_reason TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_rma_post FOREIGN KEY (post_id) REFERENCES roommate_posts (id) ON DELETE CASCADE,
    CONSTRAINT fk_rma_applicant FOREIGN KEY (applicant_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uq_rma_post_applicant UNIQUE (post_id, applicant_id)
);

-- 23. Hội thoại nhắn tin hợp nhất (1-1 Direct & Nhóm ở ghép)
CREATE TABLE IF NOT EXISTS conversations (
    id BIGSERIAL PRIMARY KEY,
    type VARCHAR(30) NOT NULL CHECK (type IN ('DIRECT', 'ROOMMATE_GROUP')),
    direct_key VARCHAR(60) UNIQUE,
    post_id BIGINT UNIQUE,
    last_message_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_conv_post FOREIGN KEY (post_id) REFERENCES roommate_posts (id) ON DELETE CASCADE
);

-- 23b. Thành viên tham gia hội thoại & mốc đã đọc
CREATE TABLE IF NOT EXISTS conversation_participants (
    id BIGSERIAL PRIMARY KEY,
    conversation_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    last_read_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_cp_conv FOREIGN KEY (conversation_id) REFERENCES conversations (id) ON DELETE CASCADE,
    CONSTRAINT fk_cp_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uq_cp_conv_user UNIQUE (conversation_id, user_id)
);

-- 23c. Tin nhắn hợp nhất (1-1 & Nhóm ở ghép)
CREATE TABLE IF NOT EXISTS chat_messages (
    id BIGSERIAL PRIMARY KEY,
    conversation_id BIGINT NOT NULL,
    sender_id BIGINT NOT NULL,
    message_type VARCHAR(20) NOT NULL DEFAULT 'TEXT' CHECK (message_type IN ('TEXT', 'IMAGE')),
    content TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_cm_conv FOREIGN KEY (conversation_id) REFERENCES conversations (id) ON DELETE CASCADE,
    CONSTRAINT fk_cm_sender FOREIGN KEY (sender_id) REFERENCES users (id) ON DELETE CASCADE
);

-- 24. Báo xấu chủ trọ (Reports - tố cáo trực tiếp chủ trọ)
CREATE TABLE IF NOT EXISTS reports (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    reporter_id BIGINT NOT NULL,
    landlord_id BIGINT NOT NULL,
    violation_type VARCHAR(40) NOT NULL CHECK (violation_type IN ('DEPOSIT_FRAUD', 'FAKE_INFO', 'HARASSMENT', 'OTHER')),
    description TEXT NOT NULL,
    evidence_images TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'RESOLVED', 'REJECTED')),
    admin_action VARCHAR(40) CHECK (admin_action IS NULL OR admin_action IN ('DISMISS', 'WARN_USER', 'BAN_USER')),
    conclusion_note TEXT,
    handled_by BIGINT,
    handled_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reports_reporter FOREIGN KEY (reporter_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_reports_landlord FOREIGN KEY (landlord_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_reports_handler FOREIGN KEY (handled_by) REFERENCES users (id) ON DELETE SET NULL
);

-- =============================================================================
-- PHẦN 3: HỆ THỐNG CHỈ MỤC (PERFORMANCE INDEXES - ĐÃ LOẠI BỎ INDEX TRÙNG UNIQUE/COMPOSITE)
-- =============================================================================
CREATE INDEX IF NOT EXISTS idx_refresh_tokens_user_id ON refresh_tokens (user_id);

CREATE INDEX IF NOT EXISTS idx_buildings_landlord_id ON buildings (landlord_id);
CREATE INDEX IF NOT EXISTS idx_rooms_landlord_id ON rooms (landlord_id);
CREATE INDEX IF NOT EXISTS idx_rooms_status ON rooms (status);
CREATE INDEX IF NOT EXISTS idx_rooms_public_status ON rooms (is_public, status);
CREATE INDEX IF NOT EXISTS idx_rooms_bld_status ON rooms (building_id, status);
CREATE INDEX IF NOT EXISTS idx_rooms_moderation_status ON rooms (moderation_status);
CREATE INDEX IF NOT EXISTS idx_rooms_risk_score ON rooms (risk_score);

CREATE INDEX IF NOT EXISTS idx_room_images_room_id ON room_images (room_id);
CREATE INDEX IF NOT EXISTS idx_room_images_image_hash ON room_images (image_hash);
CREATE INDEX IF NOT EXISTS idx_room_images_file_key ON room_images (file_key);
CREATE INDEX IF NOT EXISTS idx_room_audit_logs_room_id ON room_audit_logs (room_id);
CREATE INDEX IF NOT EXISTS idx_room_audit_logs_actor_id ON room_audit_logs (actor_id);
CREATE INDEX IF NOT EXISTS idx_room_audit_logs_created_at ON room_audit_logs (created_at DESC);

CREATE INDEX IF NOT EXISTS idx_services_landlord_id ON services (landlord_id);
CREATE INDEX IF NOT EXISTS idx_room_services_service_id ON room_services (service_id);

CREATE INDEX IF NOT EXISTS idx_tenants_landlord_id ON tenants (landlord_id);
CREATE INDEX IF NOT EXISTS idx_tenants_user_id ON tenants (user_id);

CREATE INDEX IF NOT EXISTS idx_contracts_room_id ON contracts (room_id);
CREATE INDEX IF NOT EXISTS idx_contracts_landlord_id ON contracts (landlord_id);
CREATE INDEX IF NOT EXISTS idx_contracts_status ON contracts (status);
CREATE INDEX IF NOT EXISTS idx_contracts_root_id ON contracts (root_contract_id);
CREATE INDEX IF NOT EXISTS idx_contracts_parent_id ON contracts (parent_contract_id);
CREATE INDEX IF NOT EXISTS idx_contract_tenants_tenant_id ON contract_tenants (tenant_id);
CREATE INDEX IF NOT EXISTS idx_contract_services_contract_id ON contract_services (contract_id);
CREATE INDEX IF NOT EXISTS idx_tenant_link_inv_user_status ON tenant_link_invitations (user_id, status);
CREATE INDEX IF NOT EXISTS idx_tenant_link_inv_contract_status ON tenant_link_invitations (contract_id, status);

CREATE INDEX IF NOT EXISTS idx_invoices_period ON invoices (billing_period);
CREATE INDEX IF NOT EXISTS idx_invoices_status ON invoices (status);
CREATE INDEX IF NOT EXISTS idx_invoices_contract_period ON invoices (contract_id, billing_period);
CREATE INDEX IF NOT EXISTS idx_invoice_items_invoice_id ON invoice_items (invoice_id);

CREATE INDEX IF NOT EXISTS idx_complaints_contract_id ON complaints (contract_id);
CREATE INDEX IF NOT EXISTS idx_complaints_tenant_id ON complaints (tenant_id);
CREATE INDEX IF NOT EXISTS idx_complaints_status ON complaints (status);
CREATE INDEX IF NOT EXISTS idx_notifications_user_unread ON notifications (user_id, is_read);

CREATE INDEX IF NOT EXISTS idx_landlord_verifications_user_id ON landlord_verifications (user_id);
CREATE INDEX IF NOT EXISTS idx_landlord_verifications_status ON landlord_verifications (status);
CREATE INDEX IF NOT EXISTS idx_landlord_verification_docs_ver_id ON landlord_verification_documents (verification_id);

CREATE INDEX IF NOT EXISTS idx_roommate_posts_author ON roommate_posts (author_id);
CREATE INDEX IF NOT EXISTS idx_roommate_posts_status ON roommate_posts (status);
CREATE INDEX IF NOT EXISTS idx_roommate_posts_expires_at ON roommate_posts (expires_at);
CREATE INDEX IF NOT EXISTS idx_post_images_post_id ON roommate_post_images (post_id);
CREATE INDEX IF NOT EXISTS idx_rma_applicant_id ON roommate_applications (applicant_id);
CREATE INDEX IF NOT EXISTS idx_rma_status ON roommate_applications (status);
CREATE INDEX IF NOT EXISTS idx_conv_type ON conversations (type);
CREATE INDEX IF NOT EXISTS idx_conv_last_message_at ON conversations (last_message_at DESC);
CREATE INDEX IF NOT EXISTS idx_cp_user_id ON conversation_participants (user_id);
CREATE INDEX IF NOT EXISTS idx_cp_conv_id ON conversation_participants (conversation_id);
CREATE INDEX IF NOT EXISTS idx_cm_conv_created ON chat_messages (conversation_id, created_at ASC);
CREATE INDEX IF NOT EXISTS idx_cm_sender_id ON chat_messages (sender_id);
CREATE INDEX IF NOT EXISTS idx_reports_landlord_status ON reports (landlord_id, status);
CREATE INDEX IF NOT EXISTS idx_reports_reporter_landlord ON reports (reporter_id, landlord_id, status);
CREATE INDEX IF NOT EXISTS idx_reports_status_created ON reports (status, created_at DESC);

-- =============================================================================
-- PHẦN 4: DỮ LIỆU MẪU KHỞI TẠO CHUẨN (Mật khẩu mặc định tất cả tài khoản: 123456)
-- =============================================================================

-- 4.1. Người dùng (Users)
INSERT INTO users (id, username, password_hash, full_name, email, phone, role, status, avatar_url, gender, gender_preference, smokes, has_pet, enabled, landlord_verified, landlord_verification_status, landlord_rejection_reason, landlord_verified_at, created_at, updated_at)
VALUES
    (1, 'admin', '$2a$10$PYpjCqa.Ha48Olk1.ko3zOIB8pNx.qco52BtGMZBFyU0kmnaJEeve', 'Quản Trị Viên Hệ Thống', 'admin@stayhub.vn', '0900000001', 'ROLE_ADMIN', 'ACTIVE', 'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150', 'MALE', 'ANY', FALSE, FALSE, TRUE, FALSE, 'UNVERIFIED', NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (2, 'landlord', '$2a$10$PYpjCqa.Ha48Olk1.ko3zOIB8pNx.qco52BtGMZBFyU0kmnaJEeve', 'Nguyễn Văn Thành', 'landlord@stayhub.vn', '0912345678', 'ROLE_LANDLORD', 'ACTIVE', 'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=150', 'MALE', 'ANY', FALSE, FALSE, TRUE, TRUE, 'VERIFIED', NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (3, 'tenant', '$2a$10$PYpjCqa.Ha48Olk1.ko3zOIB8pNx.qco52BtGMZBFyU0kmnaJEeve', 'Trần Quang Chiến', 'tenant@stayhub.vn', '0987654321', 'ROLE_TENANT', 'ACTIVE', 'https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=150', 'MALE', 'MALE_ONLY', FALSE, FALSE, TRUE, FALSE, 'UNVERIFIED', NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (4, 'tenant2', '$2a$10$PYpjCqa.Ha48Olk1.ko3zOIB8pNx.qco52BtGMZBFyU0kmnaJEeve', 'Lê Thị Mai', 'tenant2@stayhub.vn', '0934567890', 'ROLE_TENANT', 'ACTIVE', 'https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=150', 'FEMALE', 'FEMALE_ONLY', FALSE, FALSE, TRUE, FALSE, 'UNVERIFIED', NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (5, 'tenant3', '$2a$10$PYpjCqa.Ha48Olk1.ko3zOIB8pNx.qco52BtGMZBFyU0kmnaJEeve', 'Hoàng Đức Anh', 'ducanh@stayhub.vn', '0912888999', 'ROLE_TENANT', 'ACTIVE', 'https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=150', 'MALE', 'MALE_ONLY', FALSE, FALSE, TRUE, FALSE, 'UNVERIFIED', NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (6, 'landlord_pending', '$2a$10$PYpjCqa.Ha48Olk1.ko3zOIB8pNx.qco52BtGMZBFyU0kmnaJEeve', 'Hoàng Trọng Minh', 'minhlandlord@stayhub.vn', '0912111222', 'ROLE_LANDLORD', 'ACTIVE', 'https://images.unsplash.com/photo-1472099645785-5658abf4ff4e?w=150', 'MALE', 'ANY', FALSE, FALSE, TRUE, FALSE, 'PENDING', NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (7, 'landlord_rejected', '$2a$10$PYpjCqa.Ha48Olk1.ko3zOIB8pNx.qco52BtGMZBFyU0kmnaJEeve', 'Vũ Quốc Toàn', 'toanlandlord@stayhub.vn', '0912333444', 'ROLE_LANDLORD', 'ACTIVE', 'https://images.unsplash.com/photo-1519085360753-af0119f7cbe7?w=150', 'MALE', 'ANY', FALSE, FALSE, TRUE, FALSE, 'REJECTED', 'Ảnh chụp giấy tờ bị mờ số hiệu và thiếu dấu giáp lai công chứng. Vui lòng chụp lại rõ nét hơn.', NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 4.2. Tòa nhà / Khu trọ (Buildings)
INSERT INTO buildings (id, landlord_id, name, province_id, ward_id, address_detail, num_floors, general_rules, latitude, longitude, created_at, updated_at)
VALUES
    (1, 2, 'Tòa nhà Ánh Dương', 1, 116, 'Số 15 ngõ 68 Triều Khúc', 5, 'Giữ gìn vệ sinh chung, không làm ồn sau 23h, khóa cổng cẩn thận.', 20.98520000, 105.79810000, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (2, 2, 'Chung cư Mini Cầu Giấy', 1, 101, 'Ngõ 175 Xuân Thủy', 7, 'Thang máy quẹt thẻ, khóa vân tay, để xe đúng vị trí quy định.', 21.03710000, 105.78320000, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 4.3. Dịch vụ tiện ích chủ trọ (Services)
INSERT INTO services (id, landlord_id, name, category, unit, unit_price, billing_method, created_at, updated_at)
VALUES
    (1, 2, 'Tiền điện sinh hoạt', 'ELECTRICITY', 'kWh', 3500, 'METER_INDEX', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (2, 2, 'Tiền nước sinh hoạt', 'WATER', 'm3', 25000, 'METER_INDEX', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (3, 2, 'Internet Wifi tốc độ cao', 'INTERNET', 'phòng/tháng', 100000, 'FIXED_PER_ROOM', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (4, 2, 'Vệ sinh hành lang & rác', 'CLEANING', 'người/tháng', 50000, 'FIXED_PER_PERSON', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 4.4. Phòng trọ (Rooms)
INSERT INTO rooms (id, building_id, landlord_id, name, province_id, ward_id, amenities_mask, address_detail, floor, area, listed_price, standard_deposit, max_capacity, current_occupancy, furnishing_level, description, status, cover_image_url, risk_score, moderation_status, latitude, longitude, is_public, created_at, updated_at)
VALUES
    (1, 1, 2, 'Phòng 101 - Ban công thoáng', 1, 116, 183, 'Số 15 ngõ 68 Triều Khúc', 1, 28.50, 3500000, 3500000, 2, 0, 'FULL', 'Phòng tầng 1 thoáng mát có ban công, cửa sổ đón gió tự nhiên.', 'AVAILABLE', 'https://images.unsplash.com/photo-1522708323590-d24dbb6b0267?w=800', 0, 'APPROVED', 20.98520000, 105.79810000, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (2, 1, 2, 'Phòng 102 - Khép kín cao cấp', 1, 116, 783, 'Số 15 ngõ 68 Triều Khúc', 1, 32.00, 3800000, 3800000, 3, 2, 'FULL', 'Phòng tầng 1 khép kín, có gác xép kiên cố, để xe miễn phí.', 'OCCUPIED', 'https://images.unsplash.com/photo-1502672260266-1c1ef2d93688?w=800', 0, 'APPROVED', 20.98525000, 105.79820000, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (3, 1, 2, 'Phòng 201 - View phố thoáng đãng', 1, 116, 71, 'Số 15 ngõ 68 Triều Khúc', 2, 35.00, 4200000, 4200000, 3, 0, 'FULL', 'Phòng tầng 2 view thoáng mát, bếp nấu ăn riêng biệt.', 'AVAILABLE', 'https://images.unsplash.com/photo-1598928506311-c55ded91a20c?w=800', 0, 'APPROVED', 20.98530000, 105.79830000, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (4, 2, 2, 'Phòng 302 - Studio Xuân Thủy', 1, 101, 6149, 'Ngõ 175 Xuân Thủy', 3, 30.00, 4400000, 4400000, 2, 1, 'FULL', 'Gần ĐH Sư Phạm, ĐH Quốc Gia, full nội thất cao cấp.', 'OCCUPIED', 'https://images.unsplash.com/photo-1502005229762-ee1b2da94088?w=800', 0, 'APPROVED', 21.03710000, 105.78320000, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (5, NULL, 2, 'Nhà trọ độc lập Bách Khoa', 1, 111, 67, 'Số 25 ngõ 40 Tạ Quang Bửu', 1, 25.00, 3200000, 3200000, 2, 0, 'BASIC', 'Nhà trọ riêng độc lập không chung chủ, giờ giấc tự do, gần ĐHBK Hà Nội.', 'AVAILABLE', 'https://images.unsplash.com/photo-1513694203232-719a280e022f?w=800', 0, 'APPROVED', 21.00560000, 105.84330000, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 4.5. Ảnh phòng trọ (Room Images)
INSERT INTO room_images (id, room_id, image_url, display_order, image_hash, created_at)
VALUES
    (1, 1, 'https://images.unsplash.com/photo-1522708323590-d24dbb6b0267?w=800', 0, 'f0e1d2c3b4a59687', CURRENT_TIMESTAMP),
    (2, 2, 'https://images.unsplash.com/photo-1502672260266-1c1ef2d93688?w=800', 0, '1234567890abcdef', CURRENT_TIMESTAMP),
    (3, 2, 'https://images.unsplash.com/photo-1560448204-e02f11c3d0e2?w=800', 1, 'fedcba0987654321', CURRENT_TIMESTAMP),
    (4, 4, 'https://images.unsplash.com/photo-1502005229762-ee1b2da94088?w=800', 0, 'aabbccddeeff0011', CURRENT_TIMESTAMP),
    (5, 5, 'https://images.unsplash.com/photo-1513694203232-719a280e022f?w=800', 0, '1122334455667788', CURRENT_TIMESTAMP);

-- 4.6. Liên kết Phòng - Dịch vụ (Room Services)
INSERT INTO room_services (room_id, service_id)
VALUES
    (1, 1), (1, 2), (1, 3), (1, 4),
    (2, 1), (2, 2), (2, 3), (2, 4),
    (3, 1), (3, 2), (3, 3), (3, 4),
    (4, 1), (4, 2), (4, 3), (4, 4),
    (5, 1), (5, 2), (5, 3);

-- 4.7. Hợp đồng thuê phòng (Contracts - kèm root_contract_id & version)
INSERT INTO contracts (id, room_id, landlord_id, start_date, end_date, rent_price, deposit_amount, payment_cycle_day, status, root_contract_id, parent_contract_id, version, terms_and_conditions, created_at, updated_at)
VALUES
    (1, 2, 2, '2026-01-01', '2027-01-01', 3800000, 3800000, 5, 'ACTIVE', 1, NULL, 1, 'Hợp đồng thuê phòng có thời hạn 12 tháng. Tiền thuê đóng định kỳ ngày mùng 5 hàng tháng. Giữ gìn trang thiết bị và tuân thủ nội quy tòa nhà.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (2, 1, 2, '2025-01-01', '2026-01-01', 3500000, 3500000, 5, 'TERMINATED', 2, NULL, 1, 'Hợp đồng thuê phòng P101 năm 2025 đã kết thúc và thanh lý.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (3, 4, 2, '2026-03-01', '2027-03-01', 4400000, 4400000, 5, 'ACTIVE', 3, NULL, 1, 'Hợp đồng thuê phòng Studio Xuân Thủy có thời hạn 12 tháng. Đóng tiền định kỳ ngày mùng 5 hàng tháng.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 4.8. Khách thuê phòng (Tenants - mỗi người thuê 1 hồ sơ duy nhất theo chủ trọ)
INSERT INTO tenants (id, landlord_id, user_id, full_name, phone, id_card_number, gender, link_status, created_at, updated_at)
VALUES
    (1, 2, 3, 'Trần Quang Chiến', '0987654321', '001202008999', 'MALE', 'LINKED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (2, 2, 5, 'Hoàng Đức Anh', '0912888999', '001202007888', 'MALE', 'PENDING', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (3, 2, 4, 'Lê Thị Mai', '0934567890', '001202006777', 'FEMALE', 'LINKED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 4.9. Liên kết Hợp đồng - Khách thuê (Contract Tenants)
INSERT INTO contract_tenants (id, contract_id, tenant_id, is_representative, is_resident, created_at, updated_at)
VALUES
    (1, 1, 1, TRUE, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (2, 1, 2, FALSE, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (3, 2, 1, TRUE, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (4, 3, 3, TRUE, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 4.10. Lời mời liên kết phòng (Tenant Link Invitations)
INSERT INTO tenant_link_invitations (id, tenant_id, user_id, contract_id, status, reject_reason, created_at, responded_at)
VALUES
    (1, 2, 5, 1, 'PENDING', NULL, CURRENT_TIMESTAMP, NULL);

-- 4.11. Dịch vụ thỏa thuận trong hợp đồng (Contract Services - đồng bộ last_index theo hóa đơn mới nhất)
INSERT INTO contract_services (id, contract_id, service_id, service_name, unit, applied_unit_price, billing_method, last_index, created_at)
VALUES
    (1, 1, 1, 'Tiền điện sinh hoạt', 'kWh', 3500, 'METER_INDEX', 235, CURRENT_TIMESTAMP),
    (2, 1, 2, 'Tiền nước sinh hoạt', 'm3', 25000, 'METER_INDEX', 24, CURRENT_TIMESTAMP),
    (3, 1, 3, 'Internet Wifi tốc độ cao', 'phòng/tháng', 100000, 'FIXED_PER_ROOM', 0, CURRENT_TIMESTAMP),
    (4, 1, 4, 'Vệ sinh hành lang & rác', 'người/tháng', 50000, 'FIXED_PER_PERSON', 0, CURRENT_TIMESTAMP),
    (5, 2, 1, 'Tiền điện sinh hoạt', 'kWh', 3500, 'METER_INDEX', 315, CURRENT_TIMESTAMP),
    (6, 2, 2, 'Tiền nước sinh hoạt', 'm3', 25000, 'METER_INDEX', 40, CURRENT_TIMESTAMP),
    (7, 3, 1, 'Tiền điện sinh hoạt', 'kWh', 3500, 'METER_INDEX', 50, CURRENT_TIMESTAMP),
    (8, 3, 2, 'Tiền nước sinh hoạt', 'm3', 25000, 'METER_INDEX', 8, CURRENT_TIMESTAMP),
    (9, 3, 3, 'Internet Wifi tốc độ cao', 'phòng/tháng', 100000, 'FIXED_PER_ROOM', 0, CURRENT_TIMESTAMP),
    (10, 3, 4, 'Vệ sinh hành lang & rác', 'người/tháng', 50000, 'FIXED_PER_PERSON', 0, CURRENT_TIMESTAMP);

-- 4.12. Hóa đơn hàng tháng (Invoices)
INSERT INTO invoices (id, contract_id, billing_period, due_date, room_price, services_amount, total_amount, paid_amount, status, payment_method, paid_at, payment_note, created_at, updated_at)
VALUES
    (1, 1, '09/2026', '2026-10-05', 3800000, 835000, 4635000, 4635000, 'PAID', 'BANK_TRANSFER', '2026-10-04 15:30:00+07', 'Đã gạch nợ thành công qua chuyển khoản ngân hàng', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (2, 1, '10/2026', CURRENT_DATE + INTERVAL '5 days', 3800000, 827500, 4627500, 0, 'UNPAID', NULL, NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (3, 2, '12/2025', '2026-01-05', 3500000, 617500, 4117500, 4117500, 'PAID', 'BANK_TRANSFER', '2026-01-04 10:00:00+07', 'Đã thanh toán đủ kỳ tháng 12/2025', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 4.13. Chi tiết khoản thu trong hóa đơn (Invoice Items - trỏ đúng contract_service_id theo từng hợp đồng)
INSERT INTO invoice_items (id, invoice_id, contract_service_id, item_type, item_name, previous_index, current_index, quantity, unit_price, amount, note)
VALUES
    (1, 2, NULL, 'ROOM_RENT', 'Tiền thuê phòng P102 (Tháng 10/2026)', NULL, NULL, 1, 3800000, 3800000, 'Tiền phòng cố định theo hợp đồng'),
    (2, 2, 1, 'SERVICE', 'Tiền điện sinh hoạt (115 kWh)', 120, 235, 115, 3500, 402500, 'Từ số 120 đến 235'),
    (3, 2, 2, 'SERVICE', 'Tiền nước sạch sinh hoạt (9 m³)', 15, 24, 9, 25000, 225000, 'Từ số 15 đến 24'),
    (4, 2, 3, 'SERVICE', 'Internet Wifi cáp quang', NULL, NULL, 1, 100000, 100000, 'Trọn gói phòng'),
    (5, 2, 4, 'SERVICE', 'Phí vệ sinh & rác thải (2 người)', NULL, NULL, 2, 50000, 100000, '50.000 đ/người/tháng'),
    (6, 1, NULL, 'ROOM_RENT', 'Tiền thuê phòng P102 (Tháng 09/2026)', NULL, NULL, 1, 3800000, 3800000, 'Tiền phòng cố định theo hợp đồng'),
    (7, 1, 1, 'SERVICE', 'Tiền điện sinh hoạt (110 kWh)', 10, 120, 110, 3500, 385000, 'Từ số 10 đến 120'),
    (8, 1, 2, 'SERVICE', 'Tiền nước sạch sinh hoạt (10 m³)', 5, 15, 10, 25000, 250000, 'Từ số 5 đến 15'),
    (9, 1, 3, 'SERVICE', 'Internet Wifi cáp quang', NULL, NULL, 1, 100000, 100000, 'Trọn gói phòng'),
    (10, 1, 4, 'SERVICE', 'Phí vệ sinh & rác thải (2 người)', NULL, NULL, 2, 50000, 100000, '50.000 đ/người/tháng'),
    (11, 3, NULL, 'ROOM_RENT', 'Tiền thuê phòng P101 (Tháng 12/2025)', NULL, NULL, 1, 3500000, 3500000, 'Kỳ thanh toán cuối cùng trước khi thanh lý'),
    (12, 3, 5, 'SERVICE', 'Tiền điện sinh hoạt (105 kWh)', 210, 315, 105, 3500, 367500, 'Từ số 210 đến 315'),
    (13, 3, 6, 'SERVICE', 'Tiền nước sinh hoạt (10 m³)', 30, 40, 10, 25000, 250000, 'Từ số 30 đến 40');

-- 4.14. Khiếu nại / Báo hỏng thiết bị (Complaints)
INSERT INTO complaints (id, contract_id, tenant_id, title, content, incident_type, severity, status, resolution_note, resolved_at, created_at, updated_at)
VALUES
    (1, 1, 1, 'Điều hòa Daikin phòng 102 chảy nước và không mát', 'Điều hòa bật 24 độ nhưng chỉ có gió thổi, dàn lạnh rò rỉ nước nhỏ giọt xuống sàn gỗ.', 'AIR_CONDITIONER', 'HIGH', 'PROCESSING', 'Chủ trọ đã tiếp nhận và hẹn thợ điện lạnh qua kiểm tra sáng mai lúc 9h.', NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (2, 1, 1, 'Bóng đèn led hành lang tầng 1 bị chập chờn', 'Đèn chớp tắt liên tục vào ban đêm gây khó quan sát khi đi lại.', 'ELECTRICITY', 'LOW', 'RESOLVED', 'Đã thay bóng Philips 18W mới lúc 15h ngày 25/09.', '2026-09-25 15:00:00+07', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 4.15. Hồ sơ xác minh chủ trọ & Nhật ký kiểm duyệt phòng
INSERT INTO landlord_verifications (id, user_id, verification_type, property_address, document_number, notes, status, rejection_reason, verified_at, verified_by, created_at, updated_at)
VALUES
    (1, 2, 'OWNERSHIP_CERTIFICATE', 'Số 15 ngõ 68 Triều Khúc, Thanh Xuân Nam, Hà Nội', 'GCN-HN-2023-8899', 'Hồ sơ sổ đỏ chính chủ đầy đủ 4 trang bản scan rõ nét.', 'VERIFIED', NULL, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (2, 6, 'OWNERSHIP_CERTIFICATE', 'Số 22 ngách 45/12 ngõ Chợ Khâm Thiên, Đống Đa, Hà Nội', 'GCN-DD-2022-4412', 'Tôi là chủ nhà trọ gồm 8 phòng cho thuê, xin xác minh để đăng bài.', 'PENDING', NULL, NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (3, 7, 'AUTHORIZATION_CONTRACT', 'Số 88 đường Cầu Giấy, Quan Hoa, Cầu Giấy, Hà Nội', 'UQ-CG-2024-0019', 'Hợp đồng ủy quyền quản lý nhà trọ từ chủ hộ.', 'REJECTED', 'Ảnh chụp giấy tờ bị mờ số hiệu và thiếu dấu giáp lai công chứng. Vui lòng chụp lại rõ nét hơn.', NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO landlord_verification_documents (id, verification_id, file_key, original_filename, stored_filename, storage_path, content_type, file_size, created_at)
VALUES
    (1, 1, 'demo-sodo-1', 'so_do_mat_truoc.jpg', 'demo-sodo-1.jpg', 'demo/so_do_1.jpg', 'image/jpeg', 1048576, CURRENT_TIMESTAMP),
    (2, 1, 'demo-sodo-2', 'so_do_so_do_nha.jpg', 'demo-sodo-2.jpg', 'demo/so_do_2.jpg', 'image/jpeg', 1572864, CURRENT_TIMESTAMP),
    (3, 2, 'demo-sodo-minh-1', 'giay_chung_nhan_nha_dat_trang1.jpg', 'demo-sodo-minh-1.jpg', 'demo/so_do_minh_1.jpg', 'image/jpeg', 1234567, CURRENT_TIMESTAMP),
    (4, 2, 'demo-sodo-minh-2', 'giay_chung_nhan_nha_dat_trang2.jpg', 'demo-sodo-minh-2.jpg', 'demo/so_do_minh_2.jpg', 'image/jpeg', 1345678, CURRENT_TIMESTAMP),
    (5, 3, 'demo-hopdong-uq-1', 'hop_dong_uy_quyen_trang1.jpg', 'demo-hopdong-uq-1.jpg', 'demo/hopdong_1.jpg', 'image/jpeg', 987654, CURRENT_TIMESTAMP);

INSERT INTO room_audit_logs (id, room_id, actor_id, action, old_status, new_status, old_moderation_status, new_moderation_status, risk_score, reason, changed_summary, created_at)
VALUES
    (1, 1, 2, 'CREATED', NULL, 'AVAILABLE', NULL, 'APPROVED', 0, 'Chủ trọ đăng tin mới', 'Khởi tạo phòng P101 - Ban công thoáng, giá 3.500.000đ, điện 3.500đ, nước 25.000đ', CURRENT_TIMESTAMP - INTERVAL '5 DAY'),
    (2, 1, 2, 'UPDATED', 'AVAILABLE', 'AVAILABLE', 'APPROVED', 'APPROVED', 0, 'Cập nhật giá và tiện nghi', 'Điều chỉnh giá niêm yết từ 3.200.000đ lên 3.500.000đ; bổ sung tiện nghi Điều hòa', CURRENT_TIMESTAMP - INTERVAL '3 DAY'),
    (3, 1, 1, 'MODERATION_APPROVED', 'AVAILABLE', 'AVAILABLE', 'PENDING_REVIEW', 'APPROVED', 0, 'Tin đăng đầy đủ thông tin, đạt chuẩn hiển thị', 'Quản trị viên đã phê duyệt công khai tin đăng', CURRENT_TIMESTAMP - INTERVAL '2 DAY'),
    (4, 3, 2, 'CREATED', NULL, 'AVAILABLE', NULL, 'PENDING_REVIEW', 45, 'Chủ trọ đăng tin mới', 'Khởi tạo phòng P201; phát hiện SĐT liên hệ ngoài sàn (Điểm rủi ro: 45/100)', CURRENT_TIMESTAMP - INTERVAL '2 DAY'),
    (5, 3, 1, 'MODERATION_APPROVED', 'AVAILABLE', 'AVAILABLE', 'PENDING_REVIEW', 'APPROVED', 0, 'Chủ trọ đã gỡ SĐT ngoài sàn, đạt chuẩn hiển thị', 'Quản trị viên đã phê duyệt công khai phòng P201', CURRENT_TIMESTAMP - INTERVAL '1 DAY');

-- 4.16. Tin đăng tìm bạn ở ghép, Đơn ứng tuyển & Chat nhóm
INSERT INTO roommate_posts (id, author_id, room_id, title, description, post_type, area_name, district, city, share_price, total_room_price, needed_roommates, current_roommates, latitude, longitude, radius_km, gender_preference, is_no_smoking, is_pet_friendly, is_auto_approve, service_details, status, expires_at, created_at, updated_at)
VALUES
    (1, 3, 2, 'Tìm 1 bạn nam ở ghép phòng 32m2 khép kín Triều Khúc, full đồ', 'Phòng rộng rãi sạch sẽ, có gác xép, điều hòa, máy giặt, tủ lạnh riêng. Tiêu chuẩn ở gọn gàng văn minh, giữ yên tĩnh sau 23h.', 'HAS_ROOM', 'Số 15 ngõ 68 Triều Khúc, Thanh Xuân Nam', 'Thanh Xuân', 'Hà Nội', 1900000.00, 3800000.00, 1, 1, 20.98525000, 105.79820000, 3.0, 'MALE_ONLY', TRUE, FALSE, FALSE, '[{"name":"Tiền điện sinh hoạt","unitPrice":3500,"unit":"kWh","billingMethod":"METER_INDEX"},{"name":"Tiền nước sinh hoạt","unitPrice":25000,"unit":"m3","billingMethod":"METER_INDEX"},{"name":"Internet Wifi tốc độ cao","unitPrice":100000,"unit":"phòng/tháng","billingMethod":"FIXED_PER_ROOM"},{"name":"Vệ sinh hành lang & rác","unitPrice":50000,"unit":"người/tháng","billingMethod":"FIXED_PER_PERSON"}]', 'OPEN', CURRENT_TIMESTAMP + INTERVAL '30 days', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (2, 4, 4, 'Tìm bạn nữ ở ghép CCMN Cầu Giấy gần ĐH Quốc Gia, ban công thoáng mát', 'Chung cư mini mới xây, thang máy quẹt thẻ, bảo vệ 24/7. Tìm 1 bạn nữ ngoan ngoãn chia sẻ tiền phòng.', 'HAS_ROOM', 'Ngõ 175 Xuân Thủy, Dịch Vọng Hậu', 'Cầu Giấy', 'Hà Nội', 2200000.00, 4400000.00, 1, 1, 21.03710000, 105.78320000, 2.5, 'FEMALE_ONLY', TRUE, FALSE, TRUE, '[{"name":"Tiền điện sinh hoạt","unitPrice":3500,"unit":"kWh","billingMethod":"METER_INDEX"},{"name":"Tiền nước sinh hoạt","unitPrice":25000,"unit":"m3","billingMethod":"METER_INDEX"},{"name":"Internet Wifi tốc độ cao","unitPrice":100000,"unit":"phòng/tháng","billingMethod":"FIXED_PER_ROOM"},{"name":"Vệ sinh hành lang & rác","unitPrice":50000,"unit":"người/tháng","billingMethod":"FIXED_PER_PERSON"}]', 'OPEN', CURRENT_TIMESTAMP + INTERVAL '30 days', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (3, 3, NULL, 'Nhóm 2 bạn nam tìm thêm 1 bạn cùng tìm thuê nhà nguyên căn Hai Bà Trưng', 'Đang tìm nhà nguyên căn 3 phòng ngủ quanh khu vực ĐH Bách Khoa - Xây Dựng để chia tiền cho rẻ.', 'SEARCHING_ROOM', 'Khu vực Đại Cồ Việt - Tạ Quang Bửu', 'Hai Bà Trưng', 'Hà Nội', 1600000.00, 4800000.00, 2, 2, 21.00680000, 105.84520000, 4.0, 'MALE_ONLY', TRUE, TRUE, FALSE, NULL, 'OPEN', CURRENT_TIMESTAMP + INTERVAL '30 days', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO roommate_applications (id, post_id, applicant_id, intro_message, gender, is_smoking, is_pet, status, reject_reason, created_at, updated_at)
VALUES
    (1, 1, 5, 'Chào bạn Chiến, mình là Đức Anh học ĐHBK Hà Nội, tính tình gọn gàng, ít khi ở phòng ban ngày, muốn xin vào ở ghép phòng P102 Triều Khúc!', 'MALE', FALSE, FALSE, 'PENDING', NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO conversations (id, type, direct_key, post_id, last_message_at, created_at, updated_at)
VALUES
    (1, 'ROOMMATE_GROUP', NULL, 1, CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '2 days');

INSERT INTO conversation_participants (id, conversation_id, user_id, last_read_at, created_at, updated_at)
VALUES
    (1, 1, 3, CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '2 days');

INSERT INTO chat_messages (id, conversation_id, sender_id, message_type, content, created_at, updated_at)
VALUES
    (1, 1, 3, 'TEXT', 'Chào các bạn! Ai có nhu cầu ở ghép cùng mình cứ trao đổi tự nhiên tại đây nhé.', CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '2 days');

-- =============================================================================
-- PHẦN 5: ĐỒNG BỘ AUTO-INCREMENT SEQUENCES CHO POSTGRESQL (AN TOÀN CẢ BẢNG RỖNG)
-- =============================================================================
SELECT setval('users_id_seq', COALESCE((SELECT MAX(id) FROM users), 1), (SELECT COUNT(*) > 0 FROM users));
SELECT setval('refresh_tokens_id_seq', COALESCE((SELECT MAX(id) FROM refresh_tokens), 1), (SELECT COUNT(*) > 0 FROM refresh_tokens));
SELECT setval('buildings_id_seq', COALESCE((SELECT MAX(id) FROM buildings), 1), (SELECT COUNT(*) > 0 FROM buildings));
SELECT setval('rooms_id_seq', COALESCE((SELECT MAX(id) FROM rooms), 1), (SELECT COUNT(*) > 0 FROM rooms));
SELECT setval('room_images_id_seq', COALESCE((SELECT MAX(id) FROM room_images), 1), (SELECT COUNT(*) > 0 FROM room_images));
SELECT setval('room_audit_logs_id_seq', COALESCE((SELECT MAX(id) FROM room_audit_logs), 1), (SELECT COUNT(*) > 0 FROM room_audit_logs));
SELECT setval('services_id_seq', COALESCE((SELECT MAX(id) FROM services), 1), (SELECT COUNT(*) > 0 FROM services));
SELECT setval('tenants_id_seq', COALESCE((SELECT MAX(id) FROM tenants), 1), (SELECT COUNT(*) > 0 FROM tenants));
SELECT setval('contracts_id_seq', COALESCE((SELECT MAX(id) FROM contracts), 1), (SELECT COUNT(*) > 0 FROM contracts));
SELECT setval('contract_tenants_id_seq', COALESCE((SELECT MAX(id) FROM contract_tenants), 1), (SELECT COUNT(*) > 0 FROM contract_tenants));
SELECT setval('contract_services_id_seq', COALESCE((SELECT MAX(id) FROM contract_services), 1), (SELECT COUNT(*) > 0 FROM contract_services));
SELECT setval('tenant_link_invitations_id_seq', COALESCE((SELECT MAX(id) FROM tenant_link_invitations), 1), (SELECT COUNT(*) > 0 FROM tenant_link_invitations));
SELECT setval('invoices_id_seq', COALESCE((SELECT MAX(id) FROM invoices), 1), (SELECT COUNT(*) > 0 FROM invoices));
SELECT setval('invoice_items_id_seq', COALESCE((SELECT MAX(id) FROM invoice_items), 1), (SELECT COUNT(*) > 0 FROM invoice_items));
SELECT setval('complaints_id_seq', COALESCE((SELECT MAX(id) FROM complaints), 1), (SELECT COUNT(*) > 0 FROM complaints));
SELECT setval('notifications_id_seq', COALESCE((SELECT MAX(id) FROM notifications), 1), (SELECT COUNT(*) > 0 FROM notifications));
SELECT setval('landlord_verifications_id_seq', COALESCE((SELECT MAX(id) FROM landlord_verifications), 1), (SELECT COUNT(*) > 0 FROM landlord_verifications));
SELECT setval('landlord_verification_documents_id_seq', COALESCE((SELECT MAX(id) FROM landlord_verification_documents), 1), (SELECT COUNT(*) > 0 FROM landlord_verification_documents));
SELECT setval('roommate_posts_id_seq', COALESCE((SELECT MAX(id) FROM roommate_posts), 1), (SELECT COUNT(*) > 0 FROM roommate_posts));
SELECT setval('roommate_post_images_id_seq', COALESCE((SELECT MAX(id) FROM roommate_post_images), 1), (SELECT COUNT(*) > 0 FROM roommate_post_images));
SELECT setval('roommate_applications_id_seq', COALESCE((SELECT MAX(id) FROM roommate_applications), 1), (SELECT COUNT(*) > 0 FROM roommate_applications));
SELECT setval('conversations_id_seq', COALESCE((SELECT MAX(id) FROM conversations), 1), (SELECT COUNT(*) > 0 FROM conversations));
SELECT setval('conversation_participants_id_seq', COALESCE((SELECT MAX(id) FROM conversation_participants), 1), (SELECT COUNT(*) > 0 FROM conversation_participants));
SELECT setval('chat_messages_id_seq', COALESCE((SELECT MAX(id) FROM chat_messages), 1), (SELECT COUNT(*) > 0 FROM chat_messages));
SELECT setval('reports_id_seq', COALESCE((SELECT MAX(id) FROM reports), 1), (SELECT COUNT(*) > 0 FROM reports));
