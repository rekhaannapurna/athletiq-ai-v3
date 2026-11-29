"""Landmark visibility classification and Technique Confidence Map builder."""

from typing import Dict, List, Optional
from app.config import CONFIDENCE_THRESHOLDS
from app.schemas.models import ConfidenceMapLandmark, FrameMeasurement


LANDMARK_TO_JOINTS: Dict[str, List[str]] = {
    "nose": ["head_position_variation", "body_balance_indicator"],
    "left_shoulder": ["left_shoulder_angle", "left_elbow_angle", "shoulder_alignment_angle"],
    "right_shoulder": ["right_shoulder_angle", "right_elbow_angle", "shoulder_alignment_angle"],
    "left_elbow": ["left_elbow_angle"],
    "right_elbow": ["right_elbow_angle"],
    "left_wrist": ["left_elbow_angle"],
    "right_wrist": ["right_elbow_angle"],
    "left_hip": ["left_hip_angle", "left_knee_angle", "left_shoulder_angle", "hip_rotation_indicator"],
    "right_hip": ["right_hip_angle", "right_knee_angle", "right_shoulder_angle", "hip_rotation_indicator"],
    "left_knee": ["left_knee_angle", "left_hip_angle", "left_ankle_angle"],
    "right_knee": ["right_knee_angle", "right_hip_angle", "right_ankle_angle"],
    "left_ankle": ["left_knee_angle", "left_ankle_angle", "stride_consistency", "body_balance_indicator"],
    "right_ankle": ["right_knee_angle", "right_ankle_angle", "stride_consistency", "body_balance_indicator"],
}


def classify_visibility(visibility: Optional[float]) -> str:
    """Classify MediaPipe landmark visibility into HIGH / MEDIUM / LOW / NOT_AVAILABLE."""
    if visibility is None or visibility < CONFIDENCE_THRESHOLDS["LOW"]:
        return "NOT_AVAILABLE"
    if visibility < CONFIDENCE_THRESHOLDS["MEDIUM"]:
        return "LOW"
    if visibility < CONFIDENCE_THRESHOLDS["HIGH"]:
        return "MEDIUM"
    return "HIGH"


def is_tier_usable(tier: str) -> bool:
    return tier in ("HIGH", "MEDIUM")


def explain_tier(landmark_name: str, tier: str, avg_vis: Optional[float]) -> str:
    vis_pct = f"{round(avg_vis * 100)}%" if avg_vis is not None else "N/A"
    if tier == "HIGH":
        return f"{landmark_name} was clearly visible across analyzed frames (avg visibility {vis_pct}). Suitable for confirmed 2D measurements."
    if tier == "MEDIUM":
        return f"{landmark_name} was partially occluded or blurred in some frames (avg visibility {vis_pct}). Treat derived angles with moderate caution."
    if tier == "LOW":
        return f"{landmark_name} had unreliable detection (avg visibility {vis_pct}). Derived joint measurements are NOT shown as confirmed results."
    return f"{landmark_name} was missing or undetectable in this video. Missing values are excluded and never treated as zero."


def build_confidence_map(frames: List[FrameMeasurement]) -> List[ConfidenceMapLandmark]:
    """Aggregate frame-level landmark detections into the Technique Confidence Map."""
    stats: Dict[str, Dict] = {name: {"vis": [], "best": None} for name in LANDMARK_TO_JOINTS}

    for frame in frames:
        for lm in frame.landmarks:
            if lm.landmark_name not in stats:
                continue
            if lm.visibility is not None:
                stats[lm.landmark_name]["vis"].append(lm.visibility)
            best = stats[lm.landmark_name]["best"]
            if lm.x is not None and lm.y is not None:
                if best is None or (lm.visibility or 0.0) > (best["vis"] or 0.0):
                    stats[lm.landmark_name]["best"] = {
                        "frame": frame.frame_number,
                        "x": lm.x,
                        "y": lm.y,
                        "vis": lm.visibility,
                    }

    result: List[ConfidenceMapLandmark] = []
    for name, joints in LANDMARK_TO_JOINTS.items():
        vis_list = stats[name]["vis"]
        avg_vis = round(sum(vis_list) / len(vis_list), 3) if vis_list else None
        tier = classify_visibility(avg_vis)
        best = stats[name]["best"]
        result.append(
            ConfidenceMapLandmark(
                landmark_name=name,
                avg_visibility=avg_vis,
                reliability_tier=tier,
                sample_count=len(vis_list),
                associated_frame=best["frame"] if best else None,
                sample_x=round(best["x"], 4) if best else None,
                sample_y=round(best["y"], 4) if best else None,
                relevant_joints=joints,
                reliability_explanation=explain_tier(name, tier, avg_vis),
            )
        )
    return result
