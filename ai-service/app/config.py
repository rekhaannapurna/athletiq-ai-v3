"""Configuration, thresholds, and validated cricket batting rule sources."""

from typing import Dict, Any

CONFIDENCE_THRESHOLDS = {
    "HIGH": 0.75,
    "MEDIUM": 0.50,
    "LOW": 0.20,
}

DEFAULT_CRICKET_BATTING_RULES: Dict[str, Dict[str, Any]] = {
    "front_knee_angle": {
        "rule_id": "CB_RULE_01",
        "label": "Front Knee Flexion Angle",
        "unit": "degrees",
        "target_min": 130.0,
        "target_max": 168.0,
        "source": "ECB / Coaching Manual Proxy: Balanced front-leg brace without rigid hyperextension (2D side/oblique projection heuristic)",
        "focus_area_key": "knee_angle_variation",
    },
    "knee_angle_variation": {
        "rule_id": "CB_RULE_02",
        "label": "Knee Angle Variation (SD)",
        "unit": "degrees",
        "target_min": 0.0,
        "target_max": 16.0,
        "source": "Cricket Batting Stability Proxy: Lower frame-to-frame variance during setup-to-impact indicates steadier base",
        "focus_area_key": "knee_angle_variation",
    },
    "head_position_variation": {
        "rule_id": "CB_RULE_03",
        "label": "Head Position Variation (Normalized)",
        "unit": "torso_ratio",
        "target_min": 0.0,
        "target_max": 0.14,
        "source": "MCC Batting Coaching Principle: Still head over balance base, normalized by torso height",
        "focus_area_key": "head_position_stability",
    },
    "shoulder_alignment_angle": {
        "rule_id": "CB_RULE_04",
        "label": "Shoulder Alignment Tilt",
        "unit": "degrees",
        "target_min": 0.0,
        "target_max": 18.0,
        "source": "Cricket Batting Alignment Proxy: Controlled shoulder tilt toward ball line in 2D image plane",
        "focus_area_key": "shoulder_alignment",
    },
    "stride_consistency": {
        "rule_id": "CB_RULE_05",
        "label": "Front-Foot Stride Consistency (SD)",
        "unit": "torso_ratio",
        "target_min": 0.0,
        "target_max": 0.18,
        "source": "Cricket Front-Foot Transfer Proxy: Repeatable ankle separation normalized by torso height",
        "focus_area_key": "front_foot_placement",
    },
    "body_balance_indicator": {
        "rule_id": "CB_RULE_06",
        "label": "Body Balance Offset (Normalized)",
        "unit": "torso_ratio",
        "target_min": 0.0,
        "target_max": 0.25,
        "source": "Cricket Balance Proxy: Head horizontal offset relative to ankle midpoint, normalized by torso height",
        "focus_area_key": "front_foot_placement",
    },
    "hip_rotation_indicator": {
        "rule_id": "CB_RULE_07",
        "label": "Hip Width Range Proxy",
        "unit": "torso_ratio",
        "target_min": 0.05,
        "target_max": 0.45,
        "source": "2D Projection Proxy: Apparent hip-span change during weight transfer (not a 3D pelvic rotation angle)",
        "focus_area_key": "front_foot_placement",
    },
}

STANDARD_LIMITATIONS = [
    "Single-camera 2D pose estimation cannot directly measure true 3D joint torques, bat speed, or physical distances in meters.",
    "Camera angle, perspective foreshortening, clothing, bat/pad occlusion, and lighting directly affect landmark visibility.",
    "Evaluation thresholds are configurable coaching heuristics for technique review and are not medically validated diagnostic standards.",
    "Missing or low-visibility landmarks are excluded from confirmed statistics and are never treated as zero.",
]
