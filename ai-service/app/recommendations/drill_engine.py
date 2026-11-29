"""Validated cricket practice recommendation engine (observation -> rule -> drill library)."""

from typing import Dict, List, Any

VERIFIED_DRILL_LIBRARY: Dict[str, Dict[str, Any]] = {
    "front_foot_placement": {
        "focus_area_key": "front_foot_placement",
        "title": "Front-Foot Placement & Stride Control",
        "target_metric": "stride_consistency",
        "practice_objective": "Establish repeatable front-foot landing distance and balanced base alignment during forward drives.",
        "drills": [
            {
                "drill_key": "cone_stride_target",
                "name": "Cone-Marked Front-Foot Target Drive",
                "description": "Place two flat markers at comfortable stride distance and shadow-drive onto the front toe/heel landing marker while holding posture for 2 seconds.",
                "sets": 3,
                "repetitions": 12,
                "duration_minutes": 15,
                "completion_criteria": "Complete 3 sets of 12 balanced shadow drives with head steady over front knee.",
            },
            {
                "drill_key": "bobble_feed_stride",
                "name": "Underarm Drop-Feed Forward Defense",
                "description": "Partner drops ball at waist height; step toward pitch of ball with toes pointing down target line.",
                "sets": 3,
                "repetitions": 10,
                "duration_minutes": 15,
                "completion_criteria": "Hold final stride position cleanly for 1 second after contact on 8/10 balls per set.",
            },
        ],
    },
    "knee_angle_variation": {
        "focus_area_key": "knee_angle_variation",
        "title": "Front-Knee Stability & Flexion Control",
        "target_metric": "knee_angle_variation",
        "practice_objective": "Reduce unwanted front-knee oscillation between stride plant and bat-ball contact.",
        "drills": [
            {
                "drill_key": "pause_at_impact_hold",
                "name": "Pause-at-Impact Front-Knee Brace",
                "description": "Execute slow-motion forward drive, pause at estimated impact frame with soft front-knee flexion, and verify balance.",
                "sets": 4,
                "repetitions": 10,
                "duration_minutes": 12,
                "completion_criteria": "Complete 4 sets without rear foot dragging or front knee locking straight.",
            },
            {
                "drill_key": "tee_drive_brace",
                "name": "Batting-Tee Controlled Drive",
                "description": "Hit stationary ball off tee focusing on stable front-knee angle through follow-through.",
                "sets": 3,
                "repetitions": 12,
                "duration_minutes": 15,
                "completion_criteria": "36 clean tee contacts maintaining steady lower-body height.",
            },
        ],
    },
    "head_position_stability": {
        "focus_area_key": "head_position_stability",
        "title": "Head Position Stability",
        "target_metric": "head_position_variation",
        "practice_objective": "Minimize lateral head drift relative to hips during stride and swing execution.",
        "drills": [
            {
                "drill_key": "eyes_level_shadow",
                "name": "Eyes-Level Mirror / Marker Shadow Swing",
                "description": "Align eyes with a horizontal reference marker while performing forward defensive and drive shadow swings.",
                "sets": 3,
                "repetitions": 15,
                "duration_minutes": 12,
                "completion_criteria": "Complete 45 shadow swings keeping chin tucked over front shoulder.",
            },
            {
                "drill_key": "one_hand_top_drill",
                "name": "Top-Hand Guided Drop-Feed",
                "description": "Play straight drives using only the top hand on slow underarm feeds to encourage head-led alignment.",
                "sets": 3,
                "repetitions": 10,
                "duration_minutes": 15,
                "completion_criteria": "30 controlled top-hand hits with eyes staying level through contact.",
            },
        ],
    },
    "shoulder_alignment": {
        "focus_area_key": "shoulder_alignment",
        "title": "Shoulder Alignment & Dip Control",
        "target_metric": "shoulder_alignment_angle",
        "practice_objective": "Maintain controlled front-shoulder lead and avoid excessive shoulder tilt during stroke play.",
        "drills": [
            {
                "drill_key": "lead_shoulder_point",
                "name": "Lead-Shoulder Target Alignment Drill",
                "description": "Start stance with lead shoulder pointing along target corridor; perform half-speed drives keeping shoulders level through impact.",
                "sets": 3,
                "repetitions": 12,
                "duration_minutes": 14,
                "completion_criteria": "Complete 36 drives without lead shoulder pulling open prematurely.",
            },
            {
                "drill_key": "wall_corridor_swing",
                "name": "Straight-Bat Corridor Check",
                "description": "Perform controlled vertical-bat drives along a chalk/tape line to prevent cross-bat shoulder collapse.",
                "sets": 3,
                "repetitions": 10,
                "duration_minutes": 12,
                "completion_criteria": "30 corridor swings with bat face aligned down the line.",
            },
        ],
    },
}


def generate_practice_plan(focus_area_key: str) -> Dict[str, Any]:
    plan = VERIFIED_DRILL_LIBRARY.get(focus_area_key)
    if plan is None:
        raise ValueError(f"Unsupported focus area '{focus_area_key}'. Must map to a verified library entry.")
    return plan
