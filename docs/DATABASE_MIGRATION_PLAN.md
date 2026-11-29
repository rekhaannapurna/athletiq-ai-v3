# ATHLETIQ AI — Database Migration Plan (MySQL 8 + Flyway)

## 1. Migration Strategy
- All schema changes are managed via **Flyway** (`backend/src/main/resources/db/migration/`) and mirrored in `database/init.sql` for standalone MySQL 8 initialization.
- Existing v1.0 tables remain intact with zero destructive modifications.
- Historical consistency is preserved via **immutable snapshots**:
  - `analyses.rule_snapshot_json` stores the exact configurable evaluation rules and thresholds active at the moment of analysis.
  - `movement_baselines.metrics_snapshot_json` preserves baseline measurements at experiment creation.
  - `experiment_results.comparison_snapshot_json` preserves calculated deltas and comparability status so historical experiment reports never change if thresholds are updated later.

## 2. Migration Files

### `V1__v1_core_schema.sql` (v1.0 Foundation)
1. `users` (`user_id`, `full_name`, `email`, `password_hash`, `role`, `is_active`, `created_at`, `updated_at`)
2. `athlete_profiles` (`athlete_id`, `user_id`, `age`, `preferred_sport`, `experience_level`, `dominant_hand`, `height_cm`, `consent_given`, `consent_timestamp`)
3. `coach_profiles` (`coach_id`, `user_id`, `specialization`, `qualification`)
4. `sports` (`sport_id`, `sport_name`, `description`, `is_active`)
5. `activities` (`activity_id`, `sport_id`, `activity_name`, `analysis_type`, `is_implemented`)
6. `videos` (`video_id`, `athlete_id`, `file_name`, `file_path`, `annotated_file_path`, `file_size`, `duration`, `fps`, `resolution_width`, `resolution_height`, `camera_angle`, `camera_quality_json`, `upload_status`, `uploaded_at`)
7. `analyses` (`analysis_id`, `video_id`, `activity_id`, `status`, `progress_percent`, `retry_count`, `error_message`, `processing_started_at`, `completed_at`, `processing_time_ms`, `summary`, `limitations_text`, `overall_confidence`, `rule_snapshot_json`, `created_at`)
8. `pose_measurements` (`measurement_id`, `analysis_id`, `frame_number`, `timestamp_sec`, `landmark_name`, `x_coordinate`, `y_coordinate`, `z_coordinate`, `visibility`, `reliability_tier`)
9. `performance_metrics` (`metric_id`, `analysis_id`, `metric_name`, `metric_label`, `metric_value`, `unit`, `confidence`, `sample_size`, `is_reliable`, `formula_ref`)
10. `recommendations` (`recommendation_id`, `analysis_id`, `observation_key`, `metric_name`, `observed_result`, `rule_reference`, `recommendation_text`, `category`, `confidence`, `is_confirmed`)
11. `coach_assignments` (`assignment_id`, `coach_id`, `athlete_id`, `assigned_at`)
12. `coach_feedback` (`feedback_id`, `coach_id`, `athlete_id`, `analysis_id`, `feedback_text`, `created_at`)
13. `notifications` (`notification_id`, `user_id`, `title`, `message`, `type`, `is_read`, `created_at`)

### `V2__v2_innovation_schema.sql` (Addendum v2.0 Entities + Validation)
1. `athlete_movement_profiles` — Longitudinal Movement DNA signature, aggregated metric trends, reliability map, consistency summary.
2. `movement_baselines` — Immutable baseline snapshots anchored to an analysis session.
3. `experiment_focus_areas` — Verified focus areas mapped to measurable metrics & cricket batting rules.
4. `practice_experiments` — Structured 7-step Change Lab experiments linking baseline analysis, focus area, target measurement, and follow-up analysis.
5. `practice_drills` — Verified drill library linked to `focus_area_id`, sets, reps, duration, and completion criteria.
6. `athlete_drill_progress` — Daily drill completion logs, adherence dates, and athlete notes.
7. `experiment_results` — Baseline vs follow-up deltas, percentage change (where meaningful), comparability check, confidence delta, and strict 4-state outcome (`MEASURABLE_CHANGE_OBSERVED`, `NO_MEANINGFUL_CHANGE_DETECTED`, `INCONCLUSIVE_INSUFFICIENT_DATA`, `VIDEOS_NOT_COMPARABLE`).
8. `coach_verifications` — Coach decision (`CONFIRMED`, `NEEDS_CORRECTION`, `NOT_APPLICABLE`, `ADDITIONAL_OBSERVATION`) stored separately from AI predictions (`recommendations`).
9. `movement_events` — Timestamped biomechanical events (`STANCE_SET`, `BACKLIFT_PEAK`, `STRIDE_PLANT`, `IMPACT_ZONE`, `FOLLOW_THROUGH`) for AI Performance Replay.
10. `athlete_milestones` — Growth Timeline events linking analyses, experiments, drills, and coach verifications.
11. `ai_assistant_conversations` — Audited, athlete-scoped Q&A turns with cited session/metric IDs.
12. `evaluation_rules` — Admin-configurable thresholds, units, rule sources, and active flags.
13. `ai_evaluation_runs` — Stored AI Accuracy Evaluation benchmark runs (MAE, landmark availability, processing success rate, latency).
14. `analysis_job_logs` — Failed-task & retry audit log for processing reliability (§20.D).

### `V3__seed_data.sql`
Seeds Sports (Cricket active; Football/Basketball/Badminton configurable future modules), Activities (`Cricket Batting` implemented), configurable Cricket Batting Evaluation Rules with documented sources, Verified Focus Areas (`front_foot_placement`, `knee_angle_variation`, `head_position_stability`, `shoulder_alignment`), Verified Practice Drills, and demo Athlete/Coach/Admin accounts (passwords BCrypt-hashed) for immediate demonstration.
