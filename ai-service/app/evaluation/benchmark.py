"""AI Accuracy Evaluation Module (§20.C).

Measures real geometric MAE against manually labelled reference coordinates,
plus actual runtime video-processing landmark availability, visibility, latency, and failure rates.
Never invents accuracy percentages.
"""

import json
import time
from pathlib import Path
from typing import Dict, Any, List
import cv2
import numpy as np

from app.measurement.geometry import calculate_joint_angle
from app.vision.pose_detector import PoseDetector
from app.vision.video_reader import VideoReadError, inspect_video


REFERENCE_PATH = Path(__file__).parent / "reference_dataset.json"


def evaluate_reference_angles() -> Dict[str, Any]:
    data = json.loads(REFERENCE_PATH.read_text(encoding="utf-8"))
    cases = data["coordinate_angle_cases"]
    errors: List[float] = []
    case_results = []
    for c in cases:
        predicted = calculate_joint_angle(tuple(c["a"]), tuple(c["b"]), tuple(c["c"]))
        expected = float(c["expected_angle_deg"])
        abs_err = abs(predicted - expected) if predicted is not None else None
        if abs_err is not None:
            errors.append(abs_err)
        case_results.append(
            {
                "case_id": c["case_id"],
                "expected_deg": expected,
                "predicted_deg": predicted,
                "abs_error_deg": round(abs_err, 4) if abs_err is not None else None,
            }
        )
    mae = round(float(np.mean(errors)), 6) if errors else None
    return {
        "dataset_name": data["dataset_name"],
        "case_count": len(cases),
        "joint_angle_mae_deg": mae,
        "cases": case_results,
    }


def evaluate_video_sample(video_path: str, max_frames: int = 20) -> Dict[str, Any]:
    start = time.perf_counter()
    try:
        meta = inspect_video(video_path)
    except VideoReadError as exc:
        return {
            "success": False,
            "error": str(exc),
            "processing_time_ms": int((time.perf_counter() - start) * 1000),
            "landmark_availability": 0.0,
            "mean_visibility": None,
        }

    cap = cv2.VideoCapture(video_path)
    visibilities: List[float] = []
    available_count = 0
    total_slots = 0
    processed_frames = 0

    try:
        with PoseDetector(static_image_mode=False, model_complexity=1) as detector:
            while processed_frames < max_frames:
                ok, frame = cap.read()
                if not ok:
                    break
                lms = detector.detect_frame(frame)
                for lm in lms:
                    total_slots += 1
                    if lm.reliability_tier in ("HIGH", "MEDIUM"):
                        available_count += 1
                    if lm.visibility is not None:
                        visibilities.append(lm.visibility)
                processed_frames += 1
    finally:
        cap.release()

    elapsed_ms = int((time.perf_counter() - start) * 1000)
    availability = round(available_count / max(1, total_slots), 4)
    mean_vis = round(float(np.mean(visibilities)), 4) if visibilities else None

    return {
        "success": processed_frames > 0,
        "frames_evaluated": processed_frames,
        "resolution": f"{meta.width}x{meta.height}",
        "processing_time_ms": elapsed_ms,
        "landmark_availability": availability,
        "mean_visibility": mean_vis,
    }


def run_benchmark(video_paths: List[str] | None = None) -> Dict[str, Any]:
    ref_eval = evaluate_reference_angles()
    video_runs = [evaluate_video_sample(vp) for vp in (video_paths or [])]
    successes = sum(1 for r in video_runs if r["success"])
    total_videos = len(video_runs)
    return {
        "reference_geometry_evaluation": ref_eval,
        "video_evaluations": video_runs,
        "video_sample_count": total_videos,
        "processing_success_rate": round(successes / total_videos, 4) if total_videos > 0 else None,
        "failure_rate": round((total_videos - successes) / total_videos, 4) if total_videos > 0 else None,
        "methodology_note": (
            "Joint-angle MAE is computed directly against known reference coordinate triplets. "
            "Landmark availability and visibility are measured directly on submitted test videos without fabricated accuracy claims."
        ),
    }
