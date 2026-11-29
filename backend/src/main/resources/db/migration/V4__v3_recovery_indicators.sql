-- ATHLETIQ AI v3.0 Non-Diagnostic Strain Indicators & Recovery Guidance

CREATE TABLE training_load_logs (
    load_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    athlete_id BIGINT NOT NULL,
    session_date DATE NOT NULL,
    rpe_score INT NOT NULL,
    duration_minutes INT NOT NULL,
    soreness_level INT NOT NULL,
    fatigue_level INT NOT NULL,
    sleep_hours DECIMAL(4, 2) NULL,
    notes TEXT NULL,
    logged_at DATETIME NOT NULL,
    CONSTRAINT fk_tll_athlete FOREIGN KEY (athlete_id) REFERENCES athlete_profiles(athlete_id) ON DELETE CASCADE
);

CREATE TABLE recovery_assessments (
    assessment_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    athlete_id BIGINT NOT NULL,
    latest_analysis_id BIGINT NULL,
    strain_level VARCHAR(30) NOT NULL,
    acute_load_minutes INT NOT NULL DEFAULT 0,
    avg_soreness DECIMAL(4, 2) NULL,
    avg_sleep_hours DECIMAL(4, 2) NULL,
    indicators_json TEXT NOT NULL,
    guidance_json TEXT NOT NULL,
    disclaimer_text TEXT NOT NULL,
    assessed_at DATETIME NOT NULL,
    CONSTRAINT fk_ra_athlete FOREIGN KEY (athlete_id) REFERENCES athlete_profiles(athlete_id) ON DELETE CASCADE
);

CREATE INDEX idx_tll_athlete_date ON training_load_logs(athlete_id, session_date);
CREATE INDEX idx_ra_athlete ON recovery_assessments(athlete_id, assessed_at);
