-- FOODSHARE Normalized MySQL 8 Schema (Flyway V1)
-- Compatible with MySQL 8 and H2 MODE=MySQL

-- 1. Colleges
CREATE TABLE colleges (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(32) NOT NULL UNIQUE,
    name VARCHAR(200) NOT NULL,
    address VARCHAR(500),
    city VARCHAR(100),
    state VARCHAR(100),
    latitude DECIMAL(10, 7),
    longitude DECIMAL(10, 7),
    contact_email VARCHAR(150),
    contact_phone VARCHAR(30),
    timezone VARCHAR(64) NOT NULL DEFAULT 'Asia/Kolkata',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. Hostels
CREATE TABLE hostels (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(150) NOT NULL,
    gender_type VARCHAR(20) NOT NULL DEFAULT 'COED',
    total_capacity INT NOT NULL DEFAULT 0,
    address VARCHAR(300),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_hostels_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT uq_hostel_college_code UNIQUE (college_id, code)
);
CREATE INDEX idx_hostels_college ON hostels(college_id);

-- 3. Hostel Rooms
CREATE TABLE hostel_rooms (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    hostel_id BIGINT NOT NULL,
    room_number VARCHAR(30) NOT NULL,
    floor_number INT NOT NULL DEFAULT 1,
    capacity INT NOT NULL DEFAULT 2,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_rooms_hostel FOREIGN KEY (hostel_id) REFERENCES hostels(id),
    CONSTRAINT uq_room_hostel_number UNIQUE (hostel_id, room_number)
);

-- 4. Users
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    phone VARCHAR(30),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    fcm_token VARCHAR(500),
    last_login_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_users_college FOREIGN KEY (college_id) REFERENCES colleges(id)
);
CREATE INDEX idx_users_college ON users(college_id);

-- 5. Roles
CREATE TABLE roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(255)
);

-- 6. User Roles
CREATE TABLE user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE
);

-- Refresh Tokens (for secure cookie-based refresh & rotation)
CREATE TABLE refresh_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    token_hash VARCHAR(255) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_rt_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
CREATE INDEX idx_rt_user ON refresh_tokens(user_id);

-- 7. Student Profiles
CREATE TABLE student_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    college_id BIGINT NOT NULL,
    hostel_id BIGINT NOT NULL,
    room_id BIGINT,
    student_code VARCHAR(50) NOT NULL,
    department VARCHAR(100),
    year_of_study INT DEFAULT 1,
    dietary_preference VARCHAR(30) NOT NULL DEFAULT 'VEG',
    allergies VARCHAR(300),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_sp_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_sp_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_sp_hostel FOREIGN KEY (hostel_id) REFERENCES hostels(id),
    CONSTRAINT fk_sp_room FOREIGN KEY (room_id) REFERENCES hostel_rooms(id),
    CONSTRAINT uq_student_college_code UNIQUE (college_id, student_code)
);
CREATE INDEX idx_sp_hostel ON student_profiles(hostel_id);
CREATE INDEX idx_sp_college ON student_profiles(college_id);

-- 8. Warden Assignments
CREATE TABLE warden_assignments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    college_id BIGINT NOT NULL,
    hostel_id BIGINT NOT NULL,
    assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_wa_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_wa_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_wa_hostel FOREIGN KEY (hostel_id) REFERENCES hostels(id),
    CONSTRAINT uq_warden_hostel UNIQUE (user_id, hostel_id)
);

-- 9. Canteens
CREATE TABLE canteens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(150) NOT NULL,
    location VARCHAR(300),
    latitude DECIMAL(10, 7),
    longitude DECIMAL(10, 7),
    capacity_per_meal INT NOT NULL DEFAULT 500,
    default_buffer_percent DECIMAL(5, 2) NOT NULL DEFAULT 5.00,
    default_non_responder_rate DECIMAL(5, 4) NOT NULL DEFAULT 0.7000,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_canteens_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT uq_canteen_college_code UNIQUE (college_id, code)
);

-- 10. Canteen Assignments
CREATE TABLE canteen_assignments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    college_id BIGINT NOT NULL,
    canteen_id BIGINT NOT NULL,
    assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_ca_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_ca_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_ca_canteen FOREIGN KEY (canteen_id) REFERENCES canteens(id),
    CONSTRAINT uq_canteen_user UNIQUE (user_id, canteen_id)
);

-- 11. Meal Types
CREATE TABLE meal_types (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    display_name VARCHAR(50) NOT NULL,
    sort_order INT NOT NULL DEFAULT 1
);

-- 12. Meal Schedules (per college configurable timings & cutoff deadlines)
CREATE TABLE meal_schedules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    meal_type_id BIGINT NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    booking_cutoff_minutes_before INT NOT NULL DEFAULT 180,
    same_day_cutoff_time TIME NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ms_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_ms_meal_type FOREIGN KEY (meal_type_id) REFERENCES meal_types(id),
    CONSTRAINT uq_ms_college_meal UNIQUE (college_id, meal_type_id)
);

-- 13. Daily Menus
CREATE TABLE daily_menus (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    canteen_id BIGINT NOT NULL,
    menu_date DATE NOT NULL,
    meal_type_id BIGINT NOT NULL,
    title VARCHAR(150),
    notes VARCHAR(500),
    published BOOLEAN NOT NULL DEFAULT TRUE,
    created_by BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_dm_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_dm_canteen FOREIGN KEY (canteen_id) REFERENCES canteens(id),
    CONSTRAINT fk_dm_meal_type FOREIGN KEY (meal_type_id) REFERENCES meal_types(id),
    CONSTRAINT uq_daily_menu UNIQUE (canteen_id, menu_date, meal_type_id)
);
CREATE INDEX idx_dm_date ON daily_menus(college_id, menu_date);

-- 14. Menu Items
CREATE TABLE menu_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    daily_menu_id BIGINT NOT NULL,
    item_name VARCHAR(150) NOT NULL,
    category VARCHAR(60) NOT NULL DEFAULT 'MAIN',
    dietary_info VARCHAR(50) NOT NULL DEFAULT 'VEG',
    allergens VARCHAR(255),
    calories INT,
    available BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_mi_daily_menu FOREIGN KEY (daily_menu_id) REFERENCES daily_menus(id) ON DELETE CASCADE
);

-- 15. Meal Bookings
CREATE TABLE meal_bookings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    hostel_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    meal_date DATE NOT NULL,
    meal_type_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL,
    locked BOOLEAN NOT NULL DEFAULT FALSE,
    booked_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    override_by BIGINT,
    override_reason VARCHAR(500),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_mb_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_mb_hostel FOREIGN KEY (hostel_id) REFERENCES hostels(id),
    CONSTRAINT fk_mb_student FOREIGN KEY (student_id) REFERENCES student_profiles(id),
    CONSTRAINT fk_mb_meal_type FOREIGN KEY (meal_type_id) REFERENCES meal_types(id),
    CONSTRAINT uq_booking_student_date_meal UNIQUE (student_id, meal_date, meal_type_id)
);
CREATE INDEX idx_mb_hostel_date ON meal_bookings(hostel_id, meal_date, meal_type_id);
CREATE INDEX idx_mb_college_date ON meal_bookings(college_id, meal_date);

-- 16. Meal Booking Audit
CREATE TABLE meal_booking_audit (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    changed_by_user_id BIGINT NOT NULL,
    previous_status VARCHAR(20),
    new_status VARCHAR(20) NOT NULL,
    change_source VARCHAR(30) NOT NULL,
    reason VARCHAR(500),
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_mba_booking FOREIGN KEY (booking_id) REFERENCES meal_bookings(id) ON DELETE CASCADE
);

-- 17. Booking Exceptions
CREATE TABLE booking_exceptions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    hostel_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    meal_date DATE NOT NULL,
    meal_type_id BIGINT NOT NULL,
    requested_status VARCHAR(20) NOT NULL,
    student_reason VARCHAR(500) NOT NULL,
    approval_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    reviewed_by BIGINT,
    review_reason VARCHAR(500),
    reviewed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_be_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_be_hostel FOREIGN KEY (hostel_id) REFERENCES hostels(id),
    CONSTRAINT fk_be_student FOREIGN KEY (student_id) REFERENCES student_profiles(id),
    CONSTRAINT fk_be_meal_type FOREIGN KEY (meal_type_id) REFERENCES meal_types(id)
);
CREATE INDEX idx_be_hostel_status ON booking_exceptions(hostel_id, approval_status);

-- 18. Hostel Meal Summaries
CREATE TABLE hostel_meal_summaries (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    hostel_id BIGINT NOT NULL,
    meal_date DATE NOT NULL,
    meal_type_id BIGINT NOT NULL,
    total_students INT NOT NULL,
    having_count INT NOT NULL,
    not_having_count INT NOT NULL,
    no_response_count INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    submitted_by BIGINT,
    submitted_at TIMESTAMP NULL,
    notes VARCHAR(500),
    CONSTRAINT fk_hms_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_hms_hostel FOREIGN KEY (hostel_id) REFERENCES hostels(id),
    CONSTRAINT fk_hms_meal_type FOREIGN KEY (meal_type_id) REFERENCES meal_types(id),
    CONSTRAINT uq_hms_hostel_date_meal UNIQUE (hostel_id, meal_date, meal_type_id)
);

-- 19. Demand Predictions
CREATE TABLE demand_predictions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    canteen_id BIGINT NOT NULL,
    meal_date DATE NOT NULL,
    meal_type_id BIGINT NOT NULL,
    total_students INT NOT NULL,
    confirmed_having INT NOT NULL,
    confirmed_not_having INT NOT NULL,
    no_response_count INT NOT NULL,
    non_responder_participation_rate DECIMAL(5, 4) NOT NULL,
    estimated_additional_demand INT NOT NULL,
    total_estimated_demand INT NOT NULL,
    buffer_percent DECIMAL(5, 2) NOT NULL,
    suggested_preparation_qty INT NOT NULL,
    overridden_qty INT,
    override_reason VARCHAR(500),
    confidence_score DECIMAL(5, 2) NOT NULL DEFAULT 0.85,
    formula_explanation TEXT NOT NULL,
    created_by BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_dp_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_dp_canteen FOREIGN KEY (canteen_id) REFERENCES canteens(id),
    CONSTRAINT fk_dp_meal_type FOREIGN KEY (meal_type_id) REFERENCES meal_types(id),
    CONSTRAINT uq_dp_canteen_date_meal UNIQUE (canteen_id, meal_date, meal_type_id)
);

-- 20. Food Preparation
CREATE TABLE food_preparation (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    canteen_id BIGINT NOT NULL,
    meal_date DATE NOT NULL,
    meal_type_id BIGINT NOT NULL,
    meal_name VARCHAR(150) NOT NULL,
    menu_summary VARCHAR(500),
    planned_qty INT NOT NULL,
    actual_prepared_qty INT NOT NULL,
    prepared_at TIMESTAMP NOT NULL,
    kitchen_location VARCHAR(150) NOT NULL,
    responsible_staff VARCHAR(150) NOT NULL,
    recorded_by BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_fp_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_fp_canteen FOREIGN KEY (canteen_id) REFERENCES canteens(id),
    CONSTRAINT fk_fp_meal_type FOREIGN KEY (meal_type_id) REFERENCES meal_types(id)
);
CREATE INDEX idx_fp_canteen_date ON food_preparation(canteen_id, meal_date);

-- 21. Food Consumption
CREATE TABLE food_consumption (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    canteen_id BIGINT NOT NULL,
    preparation_id BIGINT NOT NULL,
    meal_date DATE NOT NULL,
    meal_type_id BIGINT NOT NULL,
    meals_served INT NOT NULL,
    meals_remaining INT NOT NULL,
    actual_consumption_notes VARCHAR(500),
    recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    recorded_by BIGINT NOT NULL,
    CONSTRAINT fk_fc_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_fc_canteen FOREIGN KEY (canteen_id) REFERENCES canteens(id),
    CONSTRAINT fk_fc_prep FOREIGN KEY (preparation_id) REFERENCES food_preparation(id),
    CONSTRAINT fk_fc_meal_type FOREIGN KEY (meal_type_id) REFERENCES meal_types(id)
);

-- 22. Food Inventory
CREATE TABLE food_inventory (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    canteen_id BIGINT NOT NULL,
    item_name VARCHAR(150) NOT NULL,
    category VARCHAR(60) NOT NULL,
    quantity DECIMAL(10, 2) NOT NULL DEFAULT 0,
    unit VARCHAR(30) NOT NULL,
    reorder_level DECIMAL(10, 2) NOT NULL DEFAULT 10,
    last_updated TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_fi_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_fi_canteen FOREIGN KEY (canteen_id) REFERENCES canteens(id)
);

-- 23. Surplus Food
CREATE TABLE surplus_food (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    canteen_id BIGINT NOT NULL,
    consumption_id BIGINT,
    food_name VARCHAR(150) NOT NULL,
    food_category VARCHAR(60) NOT NULL,
    total_portions INT NOT NULL,
    available_portions INT NOT NULL,
    quantity_description VARCHAR(100) NOT NULL,
    prepared_at TIMESTAMP NOT NULL,
    storage_conditions VARCHAR(255) NOT NULL,
    packaging_details VARCHAR(255) NOT NULL,
    collection_location VARCHAR(255) NOT NULL,
    pickup_deadline TIMESTAMP NOT NULL,
    dietary_info VARCHAR(50) NOT NULL DEFAULT 'VEG',
    responsible_staff VARCHAR(150) NOT NULL,
    safety_verified BOOLEAN NOT NULL DEFAULT FALSE,
    safety_notes VARCHAR(500),
    verified_by BIGINT,
    verified_at TIMESTAMP NULL,
    image_url VARCHAR(500),
    status VARCHAR(30) NOT NULL DEFAULT 'AVAILABLE',
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_sf_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_sf_canteen FOREIGN KEY (canteen_id) REFERENCES canteens(id),
    CONSTRAINT fk_sf_consumption FOREIGN KEY (consumption_id) REFERENCES food_consumption(id)
);
CREATE INDEX idx_sf_status_deadline ON surplus_food(status, pickup_deadline);

-- 24. Organisations (NGO / Ashram / Old-Age Home)
CREATE TABLE organisations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    name VARCHAR(200) NOT NULL,
    category VARCHAR(50) NOT NULL,
    contact_person VARCHAR(150) NOT NULL,
    mobile_number VARCHAR(30) NOT NULL,
    email VARCHAR(150) NOT NULL,
    full_address VARCHAR(500) NOT NULL,
    latitude DECIMAL(10, 7) NOT NULL,
    longitude DECIMAL(10, 7) NOT NULL,
    registration_number VARCHAR(100) NOT NULL,
    people_served INT NOT NULL DEFAULT 50,
    operating_hours VARCHAR(100) NOT NULL DEFAULT '07:00 - 21:00',
    verification_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    verified_by BIGINT,
    verified_at TIMESTAMP NULL,
    rejection_reason VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_org_user FOREIGN KEY (user_id) REFERENCES users(id)
);
CREATE INDEX idx_org_status ON organisations(verification_status);

-- 25. Organisation Requirements
CREATE TABLE organisation_requirements (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    organisation_id BIGINT NOT NULL UNIQUE,
    preferred_food_categories VARCHAR(255),
    dietary_restrictions VARCHAR(255),
    min_portions INT DEFAULT 10,
    max_portions INT DEFAULT 500,
    max_distance_km DECIMAL(6, 2) DEFAULT 25.00,
    has_transport BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_or_org FOREIGN KEY (organisation_id) REFERENCES organisations(id) ON DELETE CASCADE
);

-- 26. Donation Requests
CREATE TABLE donation_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    surplus_food_id BIGINT NOT NULL,
    organisation_id BIGINT NOT NULL,
    college_id BIGINT NOT NULL,
    requested_portions INT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'ACCEPTED',
    scheduled_pickup_time TIMESTAMP NULL,
    notes VARCHAR(500),
    rejection_reason VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_dr_surplus FOREIGN KEY (surplus_food_id) REFERENCES surplus_food(id),
    CONSTRAINT fk_dr_org FOREIGN KEY (organisation_id) REFERENCES organisations(id),
    CONSTRAINT fk_dr_college FOREIGN KEY (college_id) REFERENCES colleges(id)
);
CREATE INDEX idx_dr_org ON donation_requests(organisation_id, status);

-- 27. Donation Handover
CREATE TABLE donation_handover (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    donation_request_id BIGINT NOT NULL UNIQUE,
    surplus_food_id BIGINT NOT NULL,
    organisation_id BIGINT NOT NULL,
    portions_delivered INT NOT NULL,
    handed_over_by VARCHAR(150) NOT NULL,
    received_by VARCHAR(150) NOT NULL,
    handover_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    condition_notes VARCHAR(500),
    confirmed_by_org BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_dh_request FOREIGN KEY (donation_request_id) REFERENCES donation_requests(id),
    CONSTRAINT fk_dh_surplus FOREIGN KEY (surplus_food_id) REFERENCES surplus_food(id),
    CONSTRAINT fk_dh_org FOREIGN KEY (organisation_id) REFERENCES organisations(id)
);

-- 28. Notifications
CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    college_id BIGINT,
    title VARCHAR(200) NOT NULL,
    message VARCHAR(1000) NOT NULL,
    type VARCHAR(50) NOT NULL,
    reference_type VARCHAR(50),
    reference_id BIGINT,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
CREATE INDEX idx_notif_user_read ON notifications(user_id, is_read);

-- 29. Notification Preferences
CREATE TABLE notification_preferences (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    in_app_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    push_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    email_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    booking_reminders BOOLEAN NOT NULL DEFAULT TRUE,
    surplus_alerts BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_np_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 30. Audit Logs
CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT,
    actor_user_id BIGINT,
    actor_email VARCHAR(150),
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(80) NOT NULL,
    entity_id VARCHAR(80),
    details TEXT,
    ip_address VARCHAR(64),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_audit_college_time ON audit_logs(college_id, created_at);
