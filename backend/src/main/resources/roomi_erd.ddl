-- Visual Paradigm ERD DDL (PostgreSQL compatible)
-- Synced with E:\DoAnTotNgiep\backend\src\main\resources\schema.sql (26 tables)

CREATE TABLE users (
    id BIGINT NOT NULL,
    username VARCHAR(50) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL,
    phone VARCHAR(20),
    avatar_url VARCHAR(500),
    id_card_number VARCHAR(30),
    date_of_birth DATE,
    gender VARCHAR(20),
    gender_preference VARCHAR(20),
    smokes BOOLEAN,
    has_pet BOOLEAN,
    bio TEXT,
    role VARCHAR(30) NOT NULL,
    status VARCHAR(20) NOT NULL,
    locked_reason VARCHAR(255),
    locked_until TIMESTAMP,
    failed_login_attempts INTEGER NOT NULL,
    enabled BOOLEAN NOT NULL,
    landlord_verified BOOLEAN NOT NULL,
    landlord_verification_status VARCHAR(30) NOT NULL,
    landlord_rejection_reason VARCHAR(500),
    landlord_verified_at TIMESTAMP,
    landlord_verified_by BIGINT,
    has_bad_warning BOOLEAN NOT NULL,
    warning_count INTEGER NOT NULL,
    warning_note VARCHAR(500),
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_users_username UNIQUE (username),
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT uq_users_phone UNIQUE (phone),
    CONSTRAINT uq_users_id_card_number UNIQUE (id_card_number)
);

CREATE TABLE refresh_tokens (
    id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    token VARCHAR(255) NOT NULL,
    expiry_date TIMESTAMP NOT NULL,
    revoked BOOLEAN NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_refresh_tokens_token UNIQUE (token)
);

CREATE TABLE buildings (
    id BIGINT NOT NULL,
    landlord_id BIGINT NOT NULL,
    name VARCHAR(150) NOT NULL,
    province_id INTEGER,
    ward_id INTEGER,
    address_detail VARCHAR(255) NOT NULL,
    num_floors INTEGER NOT NULL,
    general_rules TEXT,
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE rooms (
    id BIGINT NOT NULL,
    building_id BIGINT,
    landlord_id BIGINT,
    name VARCHAR(100) NOT NULL,
    province_id INTEGER,
    ward_id INTEGER,
    amenities_mask INTEGER NOT NULL,
    address_detail TEXT,
    floor INTEGER NOT NULL,
    area NUMERIC(6, 2) NOT NULL,
    listed_price BIGINT NOT NULL,
    standard_deposit BIGINT NOT NULL,
    max_capacity INTEGER NOT NULL,
    current_occupancy INTEGER NOT NULL,
    furnishing_level VARCHAR(50),
    description TEXT,
    status VARCHAR(30) NOT NULL,
    cover_image_url VARCHAR(500),
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    is_public BOOLEAN NOT NULL,
    risk_score INTEGER NOT NULL,
    risk_evaluation_details TEXT,
    moderation_status VARCHAR(50) NOT NULL,
    moderation_reason VARCHAR(500),
    moderated_at TIMESTAMP,
    moderated_by BIGINT,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE room_images (
    id BIGINT NOT NULL,
    room_id BIGINT NOT NULL,
    image_url VARCHAR(500) NOT NULL,
    display_order INTEGER NOT NULL,
    image_hash VARCHAR(64),
    storage_path VARCHAR(500),
    file_key VARCHAR(100),
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE room_audit_logs (
    id BIGINT NOT NULL,
    room_id BIGINT NOT NULL,
    actor_id BIGINT NOT NULL,
    action VARCHAR(50) NOT NULL,
    old_status VARCHAR(50),
    new_status VARCHAR(50),
    old_moderation_status VARCHAR(50),
    new_moderation_status VARCHAR(50),
    risk_score INTEGER,
    reason VARCHAR(500),
    changed_summary TEXT,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE services (
    id BIGINT NOT NULL,
    landlord_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    category VARCHAR(50) NOT NULL,
    unit VARCHAR(30) NOT NULL,
    unit_price BIGINT NOT NULL,
    billing_method VARCHAR(50) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE room_services (
    room_id BIGINT NOT NULL,
    service_id BIGINT NOT NULL,
    PRIMARY KEY (room_id, service_id)
);

CREATE TABLE tenants (
    id BIGINT NOT NULL,
    landlord_id BIGINT NOT NULL,
    user_id BIGINT,
    full_name VARCHAR(100) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    id_card_number VARCHAR(20) NOT NULL,
    gender VARCHAR(20),
    date_of_birth DATE,
    hometown VARCHAR(150),
    link_status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE contracts (
    id BIGINT NOT NULL,
    room_id BIGINT NOT NULL,
    landlord_id BIGINT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    rent_price BIGINT NOT NULL,
    deposit_amount BIGINT NOT NULL,
    payment_cycle_day INTEGER NOT NULL,
    deposit_refund_amount BIGINT,
    terminated_at TIMESTAMP,
    status VARCHAR(30) NOT NULL,
    root_contract_id BIGINT,
    parent_contract_id BIGINT,
    version INTEGER NOT NULL,
    amendment_reason VARCHAR(500),
    terms_and_conditions TEXT,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE contract_tenants (
    id BIGINT NOT NULL,
    contract_id BIGINT NOT NULL,
    tenant_id BIGINT NOT NULL,
    is_representative BOOLEAN NOT NULL,
    is_resident BOOLEAN NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_contract_tenant UNIQUE (contract_id, tenant_id)
);

CREATE TABLE contract_services (
    id BIGINT NOT NULL,
    contract_id BIGINT NOT NULL,
    service_id BIGINT,
    service_name VARCHAR(100) NOT NULL,
    unit VARCHAR(30) NOT NULL,
    applied_unit_price BIGINT NOT NULL,
    billing_method VARCHAR(50) NOT NULL,
    last_index INTEGER NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE tenant_link_invitations (
    id BIGINT NOT NULL,
    tenant_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    invited_by BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL,
    reject_reason VARCHAR(255),
    responded_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE invoices (
    id BIGINT NOT NULL,
    contract_id BIGINT NOT NULL,
    invoice_type VARCHAR(20) NOT NULL,
    billing_period VARCHAR(20) NOT NULL,
    due_date DATE NOT NULL,
    room_price BIGINT NOT NULL,
    services_amount BIGINT NOT NULL,
    total_amount BIGINT NOT NULL,
    paid_amount BIGINT NOT NULL,
    deposit_applied BIGINT NOT NULL,
    refund_amount BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL,
    paid_at TIMESTAMP,
    cancel_reason VARCHAR(255),
    payment_note TEXT,
    note TEXT,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE invoice_items (
    id BIGINT NOT NULL,
    invoice_id BIGINT NOT NULL,
    contract_service_id BIGINT,
    item_type VARCHAR(20) NOT NULL,
    item_name VARCHAR(100) NOT NULL,
    previous_index INTEGER,
    current_index INTEGER,
    quantity INTEGER NOT NULL,
    unit_price BIGINT NOT NULL,
    note VARCHAR(255),
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE complaints (
    id BIGINT NOT NULL,
    contract_id BIGINT NOT NULL,
    tenant_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    content TEXT NOT NULL,
    incident_type VARCHAR(50) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    images TEXT,
    status VARCHAR(30) NOT NULL,
    resolution_note TEXT,
    resolved_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE notifications (
    id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    content TEXT NOT NULL,
    notification_type VARCHAR(50) NOT NULL,
    related_entity_type VARCHAR(50),
    related_entity_id BIGINT,
    is_read BOOLEAN NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE landlord_verifications (
    id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    verification_type VARCHAR(50) NOT NULL,
    property_address VARCHAR(255),
    document_number VARCHAR(100),
    notes TEXT,
    status VARCHAR(30) NOT NULL,
    rejection_reason VARCHAR(500),
    verified_at TIMESTAMP,
    verified_by BIGINT,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE landlord_verification_documents (
    id BIGINT NOT NULL,
    verification_id BIGINT NOT NULL,
    file_key VARCHAR(100) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    stored_filename VARCHAR(255) NOT NULL,
    storage_path VARCHAR(500) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_landlord_ver_docs_file_key UNIQUE (file_key)
);

CREATE TABLE roommate_posts (
    id BIGINT NOT NULL,
    author_id BIGINT NOT NULL,
    room_id BIGINT,
    title VARCHAR(250) NOT NULL,
    description TEXT,
    post_type VARCHAR(30) NOT NULL,
    area_name VARCHAR(250),
    district VARCHAR(100),
    city VARCHAR(100),
    share_price NUMERIC(12, 2) NOT NULL,
    total_room_price NUMERIC(12, 2),
    needed_roommates INTEGER NOT NULL,
    current_roommates INTEGER NOT NULL,
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    radius_km DOUBLE PRECISION,
    gender_preference VARCHAR(20),
    is_no_smoking BOOLEAN,
    is_pet_friendly BOOLEAN,
    status VARCHAR(30) NOT NULL,
    is_auto_approve BOOLEAN,
    service_details TEXT,
    expires_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE roommate_post_images (
    id BIGINT NOT NULL,
    post_id BIGINT NOT NULL,
    image_url VARCHAR(500) NOT NULL,
    display_order INTEGER NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE roommate_applications (
    id BIGINT NOT NULL,
    post_id BIGINT NOT NULL,
    applicant_id BIGINT NOT NULL,
    intro_message TEXT,
    gender VARCHAR(20),
    is_smoking BOOLEAN,
    is_pet BOOLEAN,
    status VARCHAR(30) NOT NULL,
    reject_reason TEXT,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_rma_post_applicant UNIQUE (post_id, applicant_id)
);

CREATE TABLE conversations (
    id BIGINT NOT NULL,
    type VARCHAR(30) NOT NULL,
    direct_key VARCHAR(60),
    post_id BIGINT,
    last_message_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_conversations_direct_key UNIQUE (direct_key),
    CONSTRAINT uq_conversations_post_id UNIQUE (post_id)
);

CREATE TABLE conversation_participants (
    id BIGINT NOT NULL,
    conversation_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    last_read_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_cp_conv_user UNIQUE (conversation_id, user_id)
);

CREATE TABLE chat_messages (
    id BIGINT NOT NULL,
    conversation_id BIGINT NOT NULL,
    sender_id BIGINT NOT NULL,
    message_type VARCHAR(20) NOT NULL,
    content TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE reports (
    id BIGINT NOT NULL,
    code VARCHAR(30) NOT NULL,
    reporter_id BIGINT NOT NULL,
    landlord_id BIGINT NOT NULL,
    violation_type VARCHAR(40) NOT NULL,
    description TEXT NOT NULL,
    evidence_images TEXT,
    status VARCHAR(20) NOT NULL,
    admin_action VARCHAR(40),
    conclusion_note TEXT,
    handled_by BIGINT,
    handled_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_reports_code UNIQUE (code)
);

ALTER TABLE users ADD CONSTRAINT fk_users_verified_by FOREIGN KEY (landlord_verified_by) REFERENCES users (id);
ALTER TABLE refresh_tokens ADD CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users (id);
ALTER TABLE buildings ADD CONSTRAINT fk_buildings_landlord FOREIGN KEY (landlord_id) REFERENCES users (id);
ALTER TABLE rooms ADD CONSTRAINT fk_rooms_building FOREIGN KEY (building_id) REFERENCES buildings (id);
ALTER TABLE rooms ADD CONSTRAINT fk_rooms_landlord FOREIGN KEY (landlord_id) REFERENCES users (id);
ALTER TABLE rooms ADD CONSTRAINT fk_rooms_moderator FOREIGN KEY (moderated_by) REFERENCES users (id);
ALTER TABLE room_images ADD CONSTRAINT fk_room_images_room FOREIGN KEY (room_id) REFERENCES rooms (id);
ALTER TABLE room_audit_logs ADD CONSTRAINT fk_audit_room FOREIGN KEY (room_id) REFERENCES rooms (id);
ALTER TABLE room_audit_logs ADD CONSTRAINT fk_audit_actor FOREIGN KEY (actor_id) REFERENCES users (id);
ALTER TABLE services ADD CONSTRAINT fk_services_landlord FOREIGN KEY (landlord_id) REFERENCES users (id);
ALTER TABLE room_services ADD CONSTRAINT fk_room_services_room FOREIGN KEY (room_id) REFERENCES rooms (id);
ALTER TABLE room_services ADD CONSTRAINT fk_room_services_service FOREIGN KEY (service_id) REFERENCES services (id);
ALTER TABLE tenants ADD CONSTRAINT fk_tenants_landlord FOREIGN KEY (landlord_id) REFERENCES users (id);
ALTER TABLE tenants ADD CONSTRAINT fk_tenants_user FOREIGN KEY (user_id) REFERENCES users (id);
ALTER TABLE contracts ADD CONSTRAINT fk_contracts_room FOREIGN KEY (room_id) REFERENCES rooms (id);
ALTER TABLE contracts ADD CONSTRAINT fk_contracts_landlord FOREIGN KEY (landlord_id) REFERENCES users (id);
ALTER TABLE contracts ADD CONSTRAINT fk_contracts_root FOREIGN KEY (root_contract_id) REFERENCES contracts (id);
ALTER TABLE contracts ADD CONSTRAINT fk_contracts_parent FOREIGN KEY (parent_contract_id) REFERENCES contracts (id);
ALTER TABLE contract_tenants ADD CONSTRAINT fk_ct_contract FOREIGN KEY (contract_id) REFERENCES contracts (id);
ALTER TABLE contract_tenants ADD CONSTRAINT fk_ct_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id);
ALTER TABLE contract_services ADD CONSTRAINT fk_contract_services_contract FOREIGN KEY (contract_id) REFERENCES contracts (id);
ALTER TABLE contract_services ADD CONSTRAINT fk_contract_services_service FOREIGN KEY (service_id) REFERENCES services (id);
ALTER TABLE tenant_link_invitations ADD CONSTRAINT fk_tenant_link_inv_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id);
ALTER TABLE tenant_link_invitations ADD CONSTRAINT fk_tenant_link_inv_user FOREIGN KEY (user_id) REFERENCES users (id);
ALTER TABLE tenant_link_invitations ADD CONSTRAINT fk_tenant_link_inv_invited_by FOREIGN KEY (invited_by) REFERENCES users (id);
ALTER TABLE invoices ADD CONSTRAINT fk_invoices_contract FOREIGN KEY (contract_id) REFERENCES contracts (id);
ALTER TABLE invoice_items ADD CONSTRAINT fk_invoice_items_invoice FOREIGN KEY (invoice_id) REFERENCES invoices (id);
ALTER TABLE invoice_items ADD CONSTRAINT fk_invoice_items_service FOREIGN KEY (contract_service_id) REFERENCES contract_services (id);
ALTER TABLE complaints ADD CONSTRAINT fk_complaints_contract FOREIGN KEY (contract_id) REFERENCES contracts (id);
ALTER TABLE complaints ADD CONSTRAINT fk_complaints_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id);
ALTER TABLE notifications ADD CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id);
ALTER TABLE landlord_verifications ADD CONSTRAINT fk_landlord_verifications_user FOREIGN KEY (user_id) REFERENCES users (id);
ALTER TABLE landlord_verifications ADD CONSTRAINT fk_landlord_verifications_verifier FOREIGN KEY (verified_by) REFERENCES users (id);
ALTER TABLE landlord_verification_documents ADD CONSTRAINT fk_landlord_verification_docs_ver FOREIGN KEY (verification_id) REFERENCES landlord_verifications (id);
ALTER TABLE roommate_posts ADD CONSTRAINT fk_roommate_posts_author FOREIGN KEY (author_id) REFERENCES users (id);
ALTER TABLE roommate_posts ADD CONSTRAINT fk_roommate_posts_room FOREIGN KEY (room_id) REFERENCES rooms (id);
ALTER TABLE roommate_post_images ADD CONSTRAINT fk_post_images_post FOREIGN KEY (post_id) REFERENCES roommate_posts (id);
ALTER TABLE roommate_applications ADD CONSTRAINT fk_rma_post FOREIGN KEY (post_id) REFERENCES roommate_posts (id);
ALTER TABLE roommate_applications ADD CONSTRAINT fk_rma_applicant FOREIGN KEY (applicant_id) REFERENCES users (id);
ALTER TABLE conversations ADD CONSTRAINT fk_conv_post FOREIGN KEY (post_id) REFERENCES roommate_posts (id);
ALTER TABLE conversation_participants ADD CONSTRAINT fk_cp_conv FOREIGN KEY (conversation_id) REFERENCES conversations (id);
ALTER TABLE conversation_participants ADD CONSTRAINT fk_cp_user FOREIGN KEY (user_id) REFERENCES users (id);
ALTER TABLE chat_messages ADD CONSTRAINT fk_cm_conv FOREIGN KEY (conversation_id) REFERENCES conversations (id);
ALTER TABLE chat_messages ADD CONSTRAINT fk_cm_sender FOREIGN KEY (sender_id) REFERENCES users (id);
ALTER TABLE reports ADD CONSTRAINT fk_reports_reporter FOREIGN KEY (reporter_id) REFERENCES users (id);
ALTER TABLE reports ADD CONSTRAINT fk_reports_landlord FOREIGN KEY (landlord_id) REFERENCES users (id);
ALTER TABLE reports ADD CONSTRAINT fk_reports_handler FOREIGN KEY (handled_by) REFERENCES users (id);
