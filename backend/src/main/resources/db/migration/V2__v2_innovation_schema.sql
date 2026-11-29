-- ATHLETIQ AI v2.0 Innovation Addendum Schema

CREATE TABLE athlete_movement_profiles (
    profile_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    athlete_id BIGINT NOT NULL UNIQUE,
    completed_sessions INT NOT NULL DEFAULT 0,
    overall_consistency_score DECIMAL(6, 2) NULL,
    signature_json TEXT NULL,
    observed_patterns_json TEXT NULL,
    disclaimer_text TEXT NOT NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT fk_amp_athlete FOREIGN KEY (athlete_id) REFERENCES athlete_profiles(athlete_id) ON DELETE CASCADE
);

CREATE TABLE movement_baselines (
    baseline_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    athlete_id BIGINT NOT NULL,
    analysis_id BIGINT NOT NULL,
    label VARCHAR(150) NOT NULL,
    metrics_snapshot_json TEXT NOT NULL,
    video_meta_snapshot_json TEXT NOT NULL,
    created_at DATETIME NOT NULL,
    CONSTRAINT fk_mb_athlete FOREIGN KEY (athlete_id) REFERENCES athlete_profiles(athlete_id) ON DELETE CASCADE,
    CONSTRAINT fk_mb_analysis FOREIGN KEY (analysis_id) REFERENCES analyses(analysis_id) ON DELETE CASCADE
);

CREATE TABLE experiment_focus_areas (
    focus_area_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    focus_area_key VARCHAR(100) NOT NULL UNIQUE,
    title VARCHAR(150) NOT NULL,
    description TEXT NOT NULL,
    target_metric_name VARCHAR(100) NOT NULL,
    practice_objective TEXT NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE practice_experiments (
    experiment_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    athlete_id BIGINT NOT NULL,
    baseline_id BIGINT NOT NULL,
    focus_area_id BIGINT NOT NULL,
    followup_analysis_id BIGINT NULL,
    title VARCHAR(200) NOT NULL,
    practice_objective TEXT NOT NULL,
    target_measurement VARCHAR(120) NOT NULL,
    completion_criteria TEXT NOT NULL,
    target_duration_days INT NOT NULL DEFAULT 14,
    status VARCHAR(40) NOT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT fk_pe_athlete FOREIGN KEY (athlete_id) REFERENCES athlete_profiles(athlete_id) ON DELETE CASCADE,
    CONSTRAINT fk_pe_baseline FOREIGN KEY (baseline_id) REFERENCES movement_baselines(baseline_id) ON DELETE CASCADE,
    CONSTRAINT fk_pe_focus FOREIGN KEY (focus_area_id) REFERENCES experiment_focus_areas(focus_area_id),
    CONSTRAINT fk_pe_followup FOREIGN KEY (followup_analysis_id) REFERENCES analyses(analysis_id) ON DELETE SET NULL
);

CREATE TABLE practice_drills (
    drill_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    focus_area_id BIGINT NOT NULL,
    drill_key VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(160) NOT NULL,
    description TEXT NOT NULL,
    sets INT NOT NULL,
    repetitions INT NOT NULL,
    duration_minutes INT NOT NULL,
    completion_criteria TEXT NOT NULL,
    linked_metric_name VARCHAR(100) NOT NULL,
    is_verified BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_pd_focus FOREIGN KEY (focus_area_id) REFERENCES experiment_focus_areas(focus_area_id) ON DELETE CASCADE
);

CREATE TABLE athlete_drill_progress (
    progress_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    athlete_id BIGINT NOT NULL,
    experiment_id BIGINT NULL,
    drill_id BIGINT NOT NULL,
    practice_date DATE NOT NULL,
    completed_sets INT NOT NULL,
    completed_reps INT NOT NULL,
    duration_minutes INT NOT NULL,
    notes TEXT NULL,
    completed BOOLEAN NOT NULL DEFAULT TRUE,
    logged_at DATETIME NOT NULL,
    CONSTRAINT fk_adp_athlete FOREIGN KEY (athlete_id) REFERENCES athlete_profiles(athlete_id) ON DELETE CASCADE,
    CONSTRAINT fk_adp_exp FOREIGN KEY (experiment_id) REFERENCES practice_experiments(experiment_id) ON DELETE SET NULL,
    CONSTRAINT fk_adp_drill FOREIGN KEY (drill_id) REFERENCES practice_drills(drill_id) ON DELETE CASCADE
);

CREATE TABLE experiment_results (
    result_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    experiment_id BIGINT NOT NULL UNIQUE,
    outcome VARCHAR(60) NOT NULL,
    target_metric_name VARCHAR(100) NOT NULL,
    baseline_value DECIMAL(12, 4) NULL,
    followup_value DECIMAL(12, 4) NULL,
    absolute_difference DECIMAL(12, 4) NULL,
    percentage_difference DECIMAL(10, 2) NULL,
    baseline_confidence DECIMAL(6, 4) NULL,
    followup_confidence DECIMAL(6, 4) NULL,
    is_comparable BOOLEAN NOT NULL,
    comparability_notes TEXT NULL,
    quality_differences_text TEXT NULL,
    comparison_snapshot_json TEXT NOT NULL,
    summary TEXT NOT NULL,
    evaluated_at DATETIME NOT NULL,
    CONSTRAINT fk_er_exp FOREIGN KEY (experiment_id) REFERENCES practice_experiments(experiment_id) ON DELETE CASCADE
);

CREATE TABLE coach_verifications (
    verification_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    coach_id BIGINT NOT NULL,
    athlete_id BIGINT NOT NULL,
    analysis_id BIGINT NOT NULL,
    recommendation_id BIGINT NULL,
    ai_observation_snapshot TEXT NOT NULL,
    decision VARCHAR(40) NOT NULL,
    explanation TEXT NOT NULL,
    verified_at DATETIME NOT NULL,
    CONSTRAINT fk_cv_coach FOREIGN KEY (coach_id) REFERENCES coach_profiles(coach_id) ON DELETE CASCADE,
    CONSTRAINT fk_cv_athlete FOREIGN KEY (athlete_id) REFERENCES athlete_profiles(athlete_id) ON DELETE CASCADE,
    CONSTRAINT fk_cv_analysis FOREIGN KEY (analysis_id) REFERENCES analyses(analysis_id) ON DELETE CASCADE,
    CONSTRAINT fk_cv_rec FOREIGN KEY (recommendation_id) REFERENCES recommendations(recommendation_id) ON DELETE SET NULL
);

CREATE TABLE movement_events (
    event_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    analysis_id BIGINT NOT NULL,
    event_type VARCHAR(60) NOT NULL,
    label VARCHAR(150) NOT NULL,
    frame_number INT NOT NULL,
    timestamp_sec DECIMAL(10, 3) NOT NULL,
    description TEXT NOT NULL,
    confidence DECIMAL(6, 4) NULL,
    CONSTRAINT fk_me_analysis FOREIGN KEY (analysis_id) REFERENCES analyses(analysis_id) ON DELETE CASCADE
);

CREATE TABLE athlete_milestones (
    milestone_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    athlete_id BIGINT NOT NULL,
    event_type VARCHAR(60) NOT NULL,
    title VARCHAR(180) NOT NULL,
    description TEXT NOT NULL,
    related_analysis_id BIGINT NULL,
    related_experiment_id BIGINT NULL,
    occurred_at DATETIME NOT NULL,
    CONSTRAINT fk_am_athlete FOREIGN KEY (athlete_id) REFERENCES athlete_profiles(athlete_id) ON DELETE CASCADE
);

CREATE TABLE ai_assistant_conversations (
    conversation_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    athlete_id BIGINT NOT NULL,
    question TEXT NOT NULL,
    answer TEXT NOT NULL,
    citations_json TEXT NULL,
    uncertainties_json TEXT NULL,
    response_mode VARCHAR(40) NOT NULL,
    created_at DATETIME NOT NULL,
    CONSTRAINT fk_aac_athlete FOREIGN KEY (athlete_id) REFERENCES athlete_profiles(athlete_id) ON DELETE CASCADE
);

CREATE TABLE evaluation_rules (
    rule_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    activity_id BIGINT NOT NULL,
    metric_name VARCHAR(100) NOT NULL,
    metric_label VARCHAR(150) NOT NULL,
    unit VARCHAR(30) NOT NULL,
    target_min DECIMAL(12, 4) NOT NULL,
    target_max DECIMAL(12, 4) NOT NULL,
    rule_source TEXT NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at DATETIME NOT NULL,
    CONSTRAINT uq_rule_activity_metric UNIQUE (activity_id, metric_name),
    CONSTRAINT fk_rule_activity FOREIGN KEY (activity_id) REFERENCES activities(activity_id) ON DELETE CASCADE
);

CREATE TABLE ai_evaluation_runs (
    eval_run_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    dataset_name VARCHAR(200) NOT NULL,
    joint_angle_mae_deg DECIMAL(10, 6) NULL,
    video_sample_count INT NOT NULL DEFAULT 0,
    processing_success_rate DECIMAL(6, 4) NULL,
    failure_rate DECIMAL(6, 4) NULL,
    results_json TEXT NOT NULL,
    executed_at DATETIME NOT NULL
);

CREATE TABLE analysis_job_logs (
    log_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    analysis_id BIGINT NOT NULL,
    attempt_number INT NOT NULL,
    status VARCHAR(30) NOT NULL,
    message TEXT NOT NULL,
    logged_at DATETIME NOT NULL,
    CONSTRAINT fk_ajl_analysis FOREIGN KEY (analysis_id) REFERENCES analyses(analysis_id) ON DELETE CASCADE
);

CREATE INDEX idx_pe_athlete ON practice_experiments(athlete_id);
CREATE INDEX idx_adp_athlete_date ON athlete_drill_progress(athlete_id, practice_date);
CREATE INDEX idx_cv_analysis ON coach_verifications(analysis_id);
CREATE INDEX idx_me_analysis ON movement_events(analysis_id);
CREATE INDEX idx_am_athlete_time ON athlete_milestones(athlete_id, occurred_at);
CREATE INDEX idx_aac_athlete_time ON ai_assistant_conversations(athlete_id, created_at);
