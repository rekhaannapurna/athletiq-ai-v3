-- ATHLETIQ AI v1.0 Core Schema

CREATE TABLE users (
    user_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(30) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL
);

CREATE TABLE athlete_profiles (
    athlete_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    age INT NULL,
    preferred_sport VARCHAR(100) NULL,
    experience_level VARCHAR(50) NULL,
    dominant_hand VARCHAR(20) NOT NULL DEFAULT 'RIGHT',
    height_cm INT NULL,
    consent_given BOOLEAN NOT NULL DEFAULT FALSE,
    consent_timestamp DATETIME NULL,
    CONSTRAINT fk_athlete_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE TABLE coach_profiles (
    coach_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    specialization VARCHAR(100) NULL,
    qualification VARCHAR(150) NULL,
    CONSTRAINT fk_coach_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE TABLE sports (
    sport_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sport_name VARCHAR(100) NOT NULL UNIQUE,
    description TEXT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE activities (
    activity_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sport_id BIGINT NOT NULL,
    activity_name VARCHAR(100) NOT NULL,
    analysis_type VARCHAR(100) NOT NULL,
    is_implemented BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_activity_sport FOREIGN KEY (sport_id) REFERENCES sports(sport_id) ON DELETE CASCADE
);

CREATE TABLE videos (
    video_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    athlete_id BIGINT NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(500) NOT NULL,
    annotated_file_path VARCHAR(500) NULL,
    file_size BIGINT NOT NULL,
    duration DECIMAL(10, 2) NULL,
    fps DECIMAL(8, 2) NULL,
    resolution_width INT NULL,
    resolution_height INT NULL,
    orientation VARCHAR(30) NULL,
    camera_angle VARCHAR(40) NULL,
    camera_quality_json TEXT NULL,
    upload_status VARCHAR(30) NOT NULL,
    uploaded_at DATETIME NOT NULL,
    CONSTRAINT fk_video_athlete FOREIGN KEY (athlete_id) REFERENCES athlete_profiles(athlete_id) ON DELETE CASCADE
);

CREATE TABLE analyses (
    analysis_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    video_id BIGINT NOT NULL,
    activity_id BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL,
    progress_percent INT NOT NULL DEFAULT 0,
    retry_count INT NOT NULL DEFAULT 0,
    error_message TEXT NULL,
    processing_started_at DATETIME NULL,
    completed_at DATETIME NULL,
    processing_time_ms BIGINT NULL,
    summary TEXT NULL,
    limitations_text TEXT NULL,
    overall_confidence DECIMAL(6, 4) NULL,
    consistency_json TEXT NULL,
    rule_snapshot_json TEXT NULL,
    created_at DATETIME NOT NULL,
    CONSTRAINT fk_analysis_video FOREIGN KEY (video_id) REFERENCES videos(video_id) ON DELETE CASCADE,
    CONSTRAINT fk_analysis_activity FOREIGN KEY (activity_id) REFERENCES activities(activity_id)
);

CREATE TABLE pose_measurements (
    measurement_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    analysis_id BIGINT NOT NULL,
    frame_number INT NOT NULL,
    timestamp_sec DECIMAL(10, 3) NOT NULL DEFAULT 0,
    landmark_name VARCHAR(100) NOT NULL,
    x_coordinate FLOAT NULL,
    y_coordinate FLOAT NULL,
    z_coordinate FLOAT NULL,
    visibility FLOAT NULL,
    reliability_tier VARCHAR(20) NOT NULL DEFAULT 'NOT_AVAILABLE',
    CONSTRAINT fk_pose_analysis FOREIGN KEY (analysis_id) REFERENCES analyses(analysis_id) ON DELETE CASCADE
);

CREATE TABLE performance_metrics (
    metric_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    analysis_id BIGINT NOT NULL,
    metric_name VARCHAR(100) NOT NULL,
    metric_label VARCHAR(150) NOT NULL,
    metric_value DECIMAL(12, 4) NULL,
    unit VARCHAR(30) NOT NULL,
    confidence DECIMAL(6, 4) NULL,
    sample_size INT NOT NULL DEFAULT 0,
    is_reliable BOOLEAN NOT NULL DEFAULT FALSE,
    formula_ref VARCHAR(255) NULL,
    CONSTRAINT fk_metric_analysis FOREIGN KEY (analysis_id) REFERENCES analyses(analysis_id) ON DELETE CASCADE
);

CREATE TABLE recommendations (
    recommendation_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    analysis_id BIGINT NOT NULL,
    observation_key VARCHAR(120) NOT NULL,
    metric_name VARCHAR(100) NULL,
    observed_result TEXT NOT NULL,
    rule_reference TEXT NULL,
    recommendation_text TEXT NOT NULL,
    category VARCHAR(100) NOT NULL,
    confidence DECIMAL(6, 4) NULL,
    is_confirmed BOOLEAN NOT NULL DEFAULT FALSE,
    focus_area_key VARCHAR(100) NULL,
    CONSTRAINT fk_rec_analysis FOREIGN KEY (analysis_id) REFERENCES analyses(analysis_id) ON DELETE CASCADE
);

CREATE TABLE coach_assignments (
    assignment_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    coach_id BIGINT NOT NULL,
    athlete_id BIGINT NOT NULL,
    assigned_at DATETIME NOT NULL,
    CONSTRAINT uq_coach_athlete UNIQUE (coach_id, athlete_id),
    CONSTRAINT fk_assign_coach FOREIGN KEY (coach_id) REFERENCES coach_profiles(coach_id) ON DELETE CASCADE,
    CONSTRAINT fk_assign_athlete FOREIGN KEY (athlete_id) REFERENCES athlete_profiles(athlete_id) ON DELETE CASCADE
);

CREATE TABLE coach_feedback (
    feedback_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    coach_id BIGINT NOT NULL,
    athlete_id BIGINT NOT NULL,
    analysis_id BIGINT NOT NULL,
    feedback_text TEXT NOT NULL,
    created_at DATETIME NOT NULL,
    CONSTRAINT fk_fb_coach FOREIGN KEY (coach_id) REFERENCES coach_profiles(coach_id) ON DELETE CASCADE,
    CONSTRAINT fk_fb_athlete FOREIGN KEY (athlete_id) REFERENCES athlete_profiles(athlete_id) ON DELETE CASCADE,
    CONSTRAINT fk_fb_analysis FOREIGN KEY (analysis_id) REFERENCES analyses(analysis_id) ON DELETE CASCADE
);

CREATE TABLE notifications (
    notification_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(160) NOT NULL,
    message TEXT NOT NULL,
    type VARCHAR(50) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL,
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE INDEX idx_videos_athlete ON videos(athlete_id);
CREATE INDEX idx_analyses_video_status ON analyses(video_id, status);
CREATE INDEX idx_pose_analysis_frame ON pose_measurements(analysis_id, frame_number);
CREATE INDEX idx_metrics_analysis ON performance_metrics(analysis_id);
CREATE INDEX idx_notif_user_read ON notifications(user_id, is_read);
