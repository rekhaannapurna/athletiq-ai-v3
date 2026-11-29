"""Biomechanical joint-angle and movement-pattern extractor from pose sequences."""

from typing import Dict, List, Optional, Tuple
import numpy as np

from app.measurement.confidence import is_tier_usable
from app.measurement.geometry import (
    calculate_joint_angle,
    euclidean_distance,
    midpoint,
    segment_tilt_degrees,
)
from app.schemas.models import (
    FrameMeasurement,
    LandmarkPoint,
    MetricResult,
    MovementEventResult,
)

JOINT_TRIPLETS: Dict[str, Tuple[str, str, str]] = {
    "left_elbow_angle": ("left_shoulder", "left_elbow", "left_wrist"),
    "right_elbow_angle": ("right_shoulder", "right_elbow", "right_wrist"),
    "left_shoulder_angle": ("left_elbow", "left_shoulder", "left_hip"),
    "right_shoulder_angle": ("right_elbow", "right_shoulder", "right_hip"),
    "left_hip_angle": ("left_shoulder", "left_hip", "left_knee"),
    "right_hip_angle": ("right_shoulder", "right_hip", "right_knee"),
    "left_knee_angle": ("left_hip", "left_knee", "left_ankle"),
    "right_knee_angle": ("right_hip", "right_knee", "right_ankle"),
}


def _usable_xy(lm: Optional[LandmarkPoint]) -> Optional[Tuple[float, float]]:
    if lm is None or lm.x is None or lm.y is None:
        return None
    if not is_tier_usable(lm.reliability_tier):
        return None
    return (lm.x, lm.y)


def _worst_tier(tiers: List[str]) -> str:
    order = {"NOT_AVAILABLE": 0, "LOW": 1, "MEDIUM": 2, "HIGH": 3}
    return min(tiers, key=lambda t: order.get(t, 0))


def compute_frame_measurements(
    frame_number: int,
    timestamp_sec: float,
    landmarks: List[LandmarkPoint],
) -> FrameMeasurement:
    lm_map = {lm.landmark_name: lm for lm in landmarks}
    joint_angles: Dict[str, Optional[float]] = {}
    joint_confidence: Dict[str, str] = {}

    for joint_name, (a_key, b_key, c_key) in JOINT_TRIPLETS.items():
        la, lb, lc = lm_map.get(a_key), lm_map.get(b_key), lm_map.get(c_key)
        tiers = [
            la.reliability_tier if la else "NOT_AVAILABLE",
            lb.reliability_tier if lb else "NOT_AVAILABLE",
            lc.reliability_tier if lc else "NOT_AVAILABLE",
        ]
        joint_tier = _worst_tier(tiers)
        joint_confidence[joint_name] = joint_tier

        if not is_tier_usable(joint_tier):
            # Never present low-visibility / missing measurements as confirmed angles
            joint_angles[joint_name] = None
        else:
            joint_angles[joint_name] = calculate_joint_angle(
                _usable_xy(la), _usable_xy(lb), _usable_xy(lc)
            )

    return FrameMeasurement(
        frame_number=frame_number,
        timestamp_sec=round(timestamp_sec, 3),
        landmarks=landmarks,
        joint_angles=joint_angles,
        joint_confidence=joint_confidence,
    )


def aggregate_cricket_metrics(
    frames: List[FrameMeasurement],
    dominant_hand: str = "RIGHT",
) -> Tuple[List[MetricResult], List[MovementEventResult], Dict[str, List[float]]]:
    """Compute interpretable movement metrics & timestamped movement events."""
    lead_knee_key = "left_knee_angle" if dominant_hand.upper() != "LEFT" else "right_knee_angle"
    lead_knee_vals: List[float] = []
    lead_knee_vis: List[float] = []

    head_offsets: List[float] = []
    head_vis: List[float] = []

    shoulder_tilts: List[float] = []
    shoulder_vis: List[float] = []

    hip_widths: List[float] = []
    hip_vis: List[float] = []

    stride_widths: List[float] = []
    stride_vis: List[float] = []

    balance_offsets: List[float] = []
    balance_vis: List[float] = []

    wrist_heights: List[Tuple[int, float, float]] = []

    for fm in frames:
        lm_map = {lm.landmark_name: lm for lm in fm.landmarks}

        if fm.joint_angles.get(lead_knee_key) is not None:
            lead_knee_vals.append(float(fm.joint_angles[lead_knee_key]))
            hip_k, knee_k, ank_k = JOINT_TRIPLETS[lead_knee_key]
            vis_vals = [lm_map[k].visibility for k in (hip_k, knee_k, ank_k) if lm_map[k].visibility is not None]
            if vis_vals:
                lead_knee_vis.append(float(np.mean(vis_vals)))

        ls_xy = _usable_xy(lm_map.get("left_shoulder"))
        rs_xy = _usable_xy(lm_map.get("right_shoulder"))
        lh_xy = _usable_xy(lm_map.get("left_hip"))
        rh_xy = _usable_xy(lm_map.get("right_hip"))
        nose_xy = _usable_xy(lm_map.get("nose"))
        la_xy = _usable_xy(lm_map.get("left_ankle"))
        ra_xy = _usable_xy(lm_map.get("right_ankle"))

        mid_sh = midpoint(ls_xy, rs_xy)
        mid_hp = midpoint(lh_xy, rh_xy)
        torso_h = euclidean_distance(mid_sh, mid_hp)
        if torso_h is not None and torso_h < 0.04:
            torso_h = None

        if nose_xy and mid_hp and torso_h:
            head_offsets.append((nose_xy[0] - mid_hp[0]) / torso_h)
            if lm_map["nose"].visibility is not None:
                head_vis.append(lm_map["nose"].visibility)

        if ls_xy and rs_xy:
            tilt = segment_tilt_degrees(ls_xy, rs_xy)
            if tilt is not None:
                shoulder_tilts.append(tilt)
                sv = [v for v in (lm_map["left_shoulder"].visibility, lm_map["right_shoulder"].visibility) if v is not None]
                if sv:
                    shoulder_vis.append(float(np.mean(sv)))

        if lh_xy and rh_xy and torso_h:
            hip_widths.append(abs(rh_xy[0] - lh_xy[0]) / torso_h)
            hv = [v for v in (lm_map["left_hip"].visibility, lm_map["right_hip"].visibility) if v is not None]
            if hv:
                hip_vis.append(float(np.mean(hv)))

        if la_xy and ra_xy and torso_h:
            stride_widths.append(abs(ra_xy[0] - la_xy[0]) / torso_h)
            av = [v for v in (lm_map["left_ankle"].visibility, lm_map["right_ankle"].visibility) if v is not None]
            if av:
                stride_vis.append(float(np.mean(av)))

            if nose_xy:
                ank_mid_x = (la_xy[0] + ra_xy[0]) / 2.0
                balance_offsets.append(abs(nose_xy[0] - ank_mid_x) / torso_h)
                if lm_map["nose"].visibility is not None:
                    balance_vis.append(lm_map["nose"].visibility)

        lead_wrist = lm_map.get("left_wrist" if dominant_hand.upper() != "LEFT" else "right_wrist")
        if lead_wrist and lead_wrist.y is not None and is_tier_usable(lead_wrist.reliability_tier):
            wrist_heights.append((fm.frame_number, fm.timestamp_sec, lead_wrist.y))

    def _conf(vis_list: List[float]) -> Optional[float]:
        return round(float(np.mean(vis_list)), 3) if vis_list else None

    metrics: List[MetricResult] = [
        MetricResult(
            metric_name="front_knee_angle",
            metric_label="Front Knee Mean Angle",
            metric_value=round(float(np.mean(lead_knee_vals)), 2) if lead_knee_vals else None,
            unit="degrees",
            confidence=_conf(lead_knee_vis),
            sample_size=len(lead_knee_vals),
            is_reliable=len(lead_knee_vals) >= 3,
            formula_ref="arccos(clamp((hip-knee).(ankle-knee)/(|.|*|.|), -1, 1))",
        ),
        MetricResult(
            metric_name="knee_angle_variation",
            metric_label="Knee Angle Variation (SD)",
            metric_value=round(float(np.std(lead_knee_vals, ddof=1)), 2) if len(lead_knee_vals) >= 2 else None,
            unit="degrees",
            confidence=_conf(lead_knee_vis),
            sample_size=len(lead_knee_vals),
            is_reliable=len(lead_knee_vals) >= 5,
            formula_ref="Sample SD of valid front-knee angles across frames",
        ),
        MetricResult(
            metric_name="head_position_variation",
            metric_label="Head Position Variation",
            metric_value=round(float(np.std(head_offsets, ddof=1)), 4) if len(head_offsets) >= 2 else None,
            unit="torso_ratio",
            confidence=_conf(head_vis),
            sample_size=len(head_offsets),
            is_reliable=len(head_offsets) >= 5,
            formula_ref="Sample SD of (x_nose - x_mid_hip) / H_torso",
        ),
        MetricResult(
            metric_name="shoulder_alignment_angle",
            metric_label="Mean Shoulder Alignment Tilt",
            metric_value=round(float(np.mean(shoulder_tilts)), 2) if shoulder_tilts else None,
            unit="degrees",
            confidence=_conf(shoulder_vis),
            sample_size=len(shoulder_tilts),
            is_reliable=len(shoulder_tilts) >= 3,
            formula_ref="mean(atan2(|dy_shoulder|, |dx_shoulder|))",
        ),
        MetricResult(
            metric_name="hip_rotation_indicator",
            metric_label="Hip Width Range Proxy",
            metric_value=round(float(max(hip_widths) - min(hip_widths)), 4) if len(hip_widths) >= 2 else None,
            unit="torso_ratio",
            confidence=_conf(hip_vis),
            sample_size=len(hip_widths),
            is_reliable=len(hip_widths) >= 4,
            formula_ref="max(|dx_hip|/H_torso) - min(|dx_hip|/H_torso)",
        ),
        MetricResult(
            metric_name="stride_consistency",
            metric_label="Stride Width Variation (SD)",
            metric_value=round(float(np.std(stride_widths, ddof=1)), 4) if len(stride_widths) >= 2 else None,
            unit="torso_ratio",
            confidence=_conf(stride_vis),
            sample_size=len(stride_widths),
            is_reliable=len(stride_widths) >= 4,
            formula_ref="Sample SD of |x_L_ankle - x_R_ankle| / H_torso",
        ),
        MetricResult(
            metric_name="body_balance_indicator",
            metric_label="Body Balance Offset",
            metric_value=round(float(np.mean(balance_offsets)), 4) if balance_offsets else None,
            unit="torso_ratio",
            confidence=_conf(balance_vis),
            sample_size=len(balance_offsets),
            is_reliable=len(balance_offsets) >= 3,
            formula_ref="mean(|x_nose - x_ankle_mid| / H_torso)",
        ),
    ]

    # Movement events detection (for AI Performance Replay)
    events: List[MovementEventResult] = []
    if frames:
        first = frames[0]
        events.append(
            MovementEventResult(
                event_type="STANCE_SET",
                label="Initial Stance Setup",
                frame_number=first.frame_number,
                timestamp_sec=first.timestamp_sec,
                description="Opening stance alignment captured for baseline balance reference.",
                confidence=_conf(head_vis),
            )
        )

    if len(wrist_heights) >= 3:
        # Minimum y = highest wrist elevation in image coordinates (top=0)
        backlift_pt = min(wrist_heights, key=lambda t: t[2])
        events.append(
            MovementEventResult(
                event_type="BACKLIFT_PEAK",
                label="Peak Backlift Elevation",
                frame_number=backlift_pt[0],
                timestamp_sec=backlift_pt[1],
                description="Lead wrist reached highest vertical point in image frame.",
                confidence=0.8,
            )
        )
        # Maximum y after backlift = lowest hand / impact zone
        post_backlift = [pt for pt in wrist_heights if pt[0] >= backlift_pt[0]]
        if post_backlift:
            impact_pt = max(post_backlift, key=lambda t: t[2])
            events.append(
                MovementEventResult(
                    event_type="IMPACT_ZONE",
                    label="Downswing / Impact Zone",
                    frame_number=impact_pt[0],
                    timestamp_sec=impact_pt[1],
                    description="Lead wrist reached lowest arc point following backlift.",
                    confidence=0.78,
                )
            )

    if frames and len(frames) >= 2:
        last = frames[-1]
        events.append(
            MovementEventResult(
                event_type="FOLLOW_THROUGH",
                label="Follow-Through Completion",
                frame_number=last.frame_number,
                timestamp_sec=last.timestamp_sec,
                description="Final captured posture at clip completion.",
                confidence=_conf(head_vis),
            )
        )

    series_map = {
        "front_knee_angle": lead_knee_vals,
        "shoulder_alignment_angle": shoulder_tilts,
        "stride_width_ratio": stride_widths,
        "balance_offset_ratio": balance_offsets,
    }
    return metrics, events, series_map
