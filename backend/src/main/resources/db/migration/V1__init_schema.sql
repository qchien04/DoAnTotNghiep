-- =============================================================================
-- V1: Khoi tao schema 26 bang va he thong chi muc cho Roomi (PostgreSQL 14+)
-- =============================================================================
-- =============================================================================
-- PHẦN 2: ĐỊNH NGHĨA TOÀN BỘ 26 BẢNG CHUẨN HÓA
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
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_users_verified_by FOREIGN KEY (landlord_verified_by) REFERENCES users (id) ON DELETE SET NULL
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
    moderation_status VARCHAR(50) NOT NULL DEFAULT 'APPROVED' CHECK (moderation_status IN ('APPROVED', 'PENDING_REVIEW', 'REJECTED')),
    moderation_reason VARCHAR(500),
    moderated_at TIMESTAMP WITH TIME ZONE,
    moderated_by BIGINT,
    last_posted_at TIMESTAMP WITH TIME ZONE,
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
    link_status VARCHAR(30) NOT NULL DEFAULT 'NOT_LINKED' CHECK (link_status IN ('NOT_LINKED', 'PENDING', 'LINKED', 'REJECTED')),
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
    invited_by BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'CANCELLED')),
    reject_reason VARCHAR(255),
    responded_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_tenant_link_inv_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id) ON DELETE CASCADE,
    CONSTRAINT fk_tenant_link_inv_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_tenant_link_inv_invited_by FOREIGN KEY (invited_by) REFERENCES users (id) ON DELETE CASCADE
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

-- 24. Thành viên tham gia hội thoại & mốc đã đọc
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

-- 25. Tin nhắn hợp nhất (1-1 & Nhóm ở ghép)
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

-- 26. Báo xấu chủ trọ (Reports - tố cáo trực tiếp chủ trọ)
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

