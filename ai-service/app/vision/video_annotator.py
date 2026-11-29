"""Annotated video generator with confidence-colored skeleton overlay."""

from pathlib import Path
from typing import Dict, List, Tuple
import cv2
import numpy as np

from app.schemas.models import FrameMeasurement, LandmarkPoint

SKELETON_EDGES: List[Tuple[str, str]] = [
    ("left_shoulder", "right_shoulder"),
    ("left_shoulder", "left_elbow"),
    ("left_elbow", "left_wrist"),
    ("right_shoulder", "right_elbow"),
    ("right_elbow", "right_wrist"),
    ("left_shoulder", "left_hip"),
    ("right_shoulder", "right_hip"),
    ("left_hip", "right_hip"),
    ("left_hip", "left_knee"),
    ("left_knee", "left_ankle"),
    ("right_hip", "right_knee"),
    ("right_knee", "right_ankle"),
]

TIER_BGR: Dict[str, Tuple[int, int, int]] = {
    "HIGH": (94, 197, 34),        # Emerald green
    "MEDIUM": (11, 158, 245),     # Amber
    "LOW": (94, 63, 244),         # Rose/Red
    "NOT_AVAILABLE": (148, 163, 184),
}


def draw_pose_on_frame(frame: np.ndarray, fm: FrameMeasurement) -> np.ndarray:
    annotated = frame.copy()
    h, w = annotated.shape[:2]
    lm_map: Dict[str, LandmarkPoint] = {lm.landmark_name: lm for lm in fm.landmarks}

    # Draw bones
    for a_name, b_name in SKELETON_EDGES:
        a = lm_map.get(a_name)
        b = lm_map.get(b_name)
        if a and b and a.x is not None and a.y is not None and b.x is not None and b.y is not None:
            pa = (int(a.x * w), int(a.y * h))
            pb = (int(b.x * w), int(b.y * h))
            color = TIER_BGR["HIGH"] if (a.reliability_tier == "HIGH" and b.reliability_tier == "HIGH") else TIER_BGR["MEDIUM"]
            if "LOW" in (a.reliability_tier, b.reliability_tier):
                color = TIER_BGR["LOW"]
            cv2.line(annotated, pa, pb, color, 2, cv2.LINE_AA)

    # Draw joints
    for lm in fm.landmarks:
        if lm.x is None or lm.y is None:
            continue
        pt = (int(lm.x * w), int(lm.y * h))
        color = TIER_BGR.get(lm.reliability_tier, TIER_BGR["NOT_AVAILABLE"])
        cv2.circle(annotated, pt, 5, color, -1, cv2.LINE_AA)
        cv2.circle(annotated, pt, 6, (15, 23, 42), 1, cv2.LINE_AA)

    # HUD banner
    cv2.rectangle(annotated, (8, 8), (min(w - 8, 430), 62), (15, 23, 42), -1)
    cv2.putText(
        annotated,
        f"ATHLETIQ AI | Frame {fm.frame_number} ({fm.timestamp_sec:.2f}s)",
        (16, 28),
        cv2.FONT_HERSHEY_SIMPLEX,
        0.52,
        (248, 250, 252),
        1,
        cv2.LINE_AA,
    )
    lk = fm.joint_angles.get("left_knee_angle")
    rk = fm.joint_angles.get("right_knee_angle")
    lk_txt = f"{lk:.0f}deg" if lk is not None else "N/A"
    rk_txt = f"{rk:.0f}deg" if rk is not None else "N/A"
    cv2.putText(
        annotated,
        f"L-Knee: {lk_txt} | R-Knee: {rk_txt}",
        (16, 50),
        cv2.FONT_HERSHEY_SIMPLEX,
        0.48,
        (56, 189, 248),
        1,
        cv2.LINE_AA,
    )
    return annotated


def write_annotated_video(
    source_video_path: str,
    output_video_path: str,
    frame_measurements: List[FrameMeasurement],
    fps: float,
    width: int,
    height: int,
) -> str:
    out_path = Path(output_video_path)
    out_path.parent.mkdir(parents=True, exist_ok=True)

    fm_by_idx = {fm.frame_number: fm for fm in frame_measurements}
    effective_fps = fps if fps > 0 else 25.0

    # Use mp4v first for reliable headless OpenCV output, fallback to avc1
    writer = None
    for codec in ("mp4v", "avc1"):
        fourcc = cv2.VideoWriter_fourcc(*codec)
        candidate = cv2.VideoWriter(str(out_path), fourcc, effective_fps, (width, height))
        if candidate.isOpened():
            writer = candidate
            break
        candidate.release()

    if writer is None:
        raise RuntimeError("Could not initialize OpenCV VideoWriter for annotated output.")

    cap = cv2.VideoCapture(source_video_path)
    try:
        idx = 0
        last_fm = None
        while True:
            ok, frame = cap.read()
            if not ok:
                break
            fm = fm_by_idx.get(idx, last_fm)
            if fm is not None:
                last_fm = fm
                frame = draw_pose_on_frame(frame, fm)
            writer.write(frame)
            idx += 1
    finally:
        cap.release()
        writer.release()

    return str(out_path)
