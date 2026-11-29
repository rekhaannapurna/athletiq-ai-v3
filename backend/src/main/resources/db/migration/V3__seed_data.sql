-- Seed Sports, Activities, Verified Evaluation Rules, Focus Areas, and Verified Drills

INSERT INTO sports (sport_id, sport_name, description, is_active) VALUES
(1, 'Cricket', 'Video-based cricket batting pose estimation and movement analysis (validated core module).', TRUE),
(2, 'Football', 'Configurable future module (analysis rules pending validation).', TRUE),
(3, 'Basketball', 'Configurable future module (analysis rules pending validation).', TRUE),
(4, 'Badminton', 'Configurable future module (analysis rules pending validation).', TRUE);

INSERT INTO activities (activity_id, sport_id, activity_name, analysis_type, is_implemented) VALUES
(1, 1, 'Cricket Batting', 'POSE_2D_BIOMECHANICS', TRUE),
(2, 2, 'Football Kick', 'FUTURE_MODULE', FALSE),
(3, 3, 'Basketball Jump Shot', 'FUTURE_MODULE', FALSE),
(4, 4, 'Badminton Smash', 'FUTURE_MODULE', FALSE);

INSERT INTO evaluation_rules (activity_id, metric_name, metric_label, unit, target_min, target_max, rule_source, is_active, updated_at) VALUES
(1, 'front_knee_angle', 'Front Knee Flexion Angle', 'degrees', 130.0000, 168.0000, 'ECB Coaching Proxy: Soft front-knee brace without rigid hyperextension (2D heuristic)', TRUE, CURRENT_TIMESTAMP),
(1, 'knee_angle_variation', 'Knee Angle Variation (SD)', 'degrees', 0.0000, 16.0000, 'Cricket Batting Stability Proxy: Lower frame-to-frame knee variance during setup-to-impact', TRUE, CURRENT_TIMESTAMP),
(1, 'head_position_variation', 'Head Position Variation (Normalized)', 'torso_ratio', 0.0000, 0.1400, 'MCC Batting Principle: Still head relative to mid-hip normalized by torso height', TRUE, CURRENT_TIMESTAMP),
(1, 'shoulder_alignment_angle', 'Shoulder Alignment Tilt', 'degrees', 0.0000, 18.0000, 'Cricket Batting Alignment Proxy: Controlled shoulder levelness in image plane', TRUE, CURRENT_TIMESTAMP),
(1, 'stride_consistency', 'Front-Foot Stride Consistency (SD)', 'torso_ratio', 0.0000, 0.1800, 'Cricket Stride Transfer Proxy: Repeatable ankle separation normalized by torso height', TRUE, CURRENT_TIMESTAMP),
(1, 'body_balance_indicator', 'Body Balance Offset (Normalized)', 'torso_ratio', 0.0000, 0.2500, 'Cricket Balance Proxy: Nose horizontal offset relative to ankle midpoint', TRUE, CURRENT_TIMESTAMP),
(1, 'hip_rotation_indicator', 'Hip Width Range Proxy', 'torso_ratio', 0.0500, 0.4500, '2D Projection Proxy: Apparent hip-span change across frames (not true 3D pelvis angle)', TRUE, CURRENT_TIMESTAMP);

INSERT INTO experiment_focus_areas (focus_area_id, focus_area_key, title, description, target_metric_name, practice_objective, is_active) VALUES
(1, 'front_foot_placement', 'Front-Foot Placement & Stride Control', 'Standardize front-foot stride distance and balance base alignment during drives.', 'stride_consistency', 'Establish repeatable front-foot landing distance and balanced base alignment during forward drives.', TRUE),
(2, 'knee_angle_variation', 'Knee-Angle Variation & Front-Leg Stability', 'Stabilize front-knee flexion from stride plant through bat-ball contact.', 'knee_angle_variation', 'Reduce unwanted front-knee oscillation between stride plant and contact.', TRUE),
(3, 'head_position_stability', 'Head-Position Stability', 'Minimize horizontal head drift relative to the center of base during stroke play.', 'head_position_variation', 'Minimize lateral head drift relative to hips during stride and swing execution.', TRUE),
(4, 'shoulder_alignment', 'Shoulder Alignment & Dip Control', 'Keep lead shoulder aligned down the ball line without premature collapse.', 'shoulder_alignment_angle', 'Maintain controlled front-shoulder lead and avoid excessive shoulder tilt during stroke play.', TRUE);

INSERT INTO practice_drills (focus_area_id, drill_key, name, description, sets, repetitions, duration_minutes, completion_criteria, linked_metric_name, is_verified) VALUES
(1, 'cone_stride_target', 'Cone-Marked Front-Foot Target Drive', 'Place two flat markers at comfortable stride distance and shadow-drive onto the front landing marker while holding posture for 2 seconds.', 3, 12, 15, 'Complete 3 sets of 12 balanced shadow drives with head steady over front knee.', 'stride_consistency', TRUE),
(1, 'bobble_feed_stride', 'Underarm Drop-Feed Forward Defense', 'Partner drops ball at waist height; step toward pitch of ball with toes pointing down target line.', 3, 10, 15, 'Hold final stride position cleanly for 1 second after contact on 8/10 balls per set.', 'stride_consistency', TRUE),
(2, 'pause_at_impact_hold', 'Pause-at-Impact Front-Knee Brace', 'Execute slow-motion forward drive, pause at estimated impact frame with soft front-knee flexion, and verify balance.', 4, 10, 12, 'Complete 4 sets without rear foot dragging or front knee locking straight.', 'knee_angle_variation', TRUE),
(2, 'tee_drive_brace', 'Batting-Tee Controlled Drive', 'Hit stationary ball off tee focusing on stable front-knee angle through follow-through.', 3, 12, 15, '36 clean tee contacts maintaining steady lower-body height.', 'knee_angle_variation', TRUE),
(3, 'eyes_level_shadow', 'Eyes-Level Mirror / Marker Shadow Swing', 'Align eyes with a horizontal reference marker while performing forward defensive and drive shadow swings.', 3, 15, 12, 'Complete 45 shadow swings keeping chin tucked over front shoulder.', 'head_position_variation', TRUE),
(3, 'one_hand_top_drill', 'Top-Hand Guided Drop-Feed', 'Play straight drives using only the top hand on slow underarm feeds to encourage head-led alignment.', 3, 10, 15, '30 controlled top-hand hits with eyes staying level through contact.', 'head_position_variation', TRUE),
(4, 'lead_shoulder_point', 'Lead-Shoulder Target Alignment Drill', 'Start stance with lead shoulder pointing along target corridor; perform half-speed drives keeping shoulders level through impact.', 3, 12, 14, 'Complete 36 drives without lead shoulder pulling open prematurely.', 'shoulder_alignment_angle', TRUE),
(4, 'wall_corridor_swing', 'Straight-Bat Corridor Check', 'Perform controlled vertical-bat drives along a chalk/tape line to prevent cross-bat shoulder collapse.', 3, 10, 12, '30 corridor swings with bat face aligned down the line.', 'shoulder_alignment_angle', TRUE);
