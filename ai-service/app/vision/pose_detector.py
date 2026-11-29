"""MediaPipe Pose landmark extraction module."""

from typing import Dict, List, Optional
import cv2
import mediapipe as mp
import numpy as np

from app.measurement.confidence import classify_visibility
from app.schemas.models import LandmarkPoint

_MP_POSE = mp.solutions.pose

CORE_LANDMARKS: Dict[str, int] = {
    "nose": _MP_POSE.PoseLandmark.NOSE.value,
    "left_shoulder": _MP_POSE.PoseLandmark.LEFT_SHOULDER.value,
    "right_shoulder": _MP_POSE.PoseLandmark.RIGHT_SHOULDER.value,
    "left_elbow": _MP_POSE.PoseLandmark.LEFT_ELBOW.value,
    "right_elbow": _MP_POSE.PoseLandmark.RIGHT_ELBOW.value,
    "left_wrist": _MP_POSE.PoseLandmark.LEFT_WRIST.value,
    "right_wrist": _MP_POSE.PoseLandmark.RIGHT_WRIST.value,
    "left_hip": _MP_POSE.PoseLandmark.LEFT_HIP.value,
    "right_hip": _MP_POSE.PoseLandmark.RIGHT_HIP.value,
    "left_knee": _MP_POSE.PoseLandmark.LEFT_KNEE.value,
    "right_knee": _MP_POSE.PoseLandmark.RIGHT_KNEE.value,
    "left_ankle": _MP_POSE.PoseLandmark.LEFT_ANKLE.value,
    "right_ankle": _MP_POSE.PoseLandmark.RIGHT_ANKLE.value,
}


class PoseDetector:
    """Wrapper around MediaPipe Pose for consistent landmark extraction."""

    def __init__(
        self,
        static_image_mode: bool = False,
        model_complexity: int = 1,
        min_detection_confidence: float = 0.5,
        min_tracking_confidence: float = 0.5,
    ):
        self._pose = _MP_POSE.Pose(
            static_image_mode=static_image_mode,
            model_complexity=model_complexity,
            min_detection_confidence=min_detection_confidence,
            min_tracking_confidence=min_tracking_confidence,
        )

    def detect_frame(self, bgr_frame: np.ndarray) -> List[LandmarkPoint]:
        rgb = cv2.cvtColor(bgr_frame, cv2.COLOR_BGR2RGB)
        result = self._pose.process(rgb)
        if not result.pose_landmarks:
            return [
                LandmarkPoint(
                    landmark_name=name,
                    x=None,
                    y=None,
                    z=None,
                    visibility=None,
                    reliability_tier="NOT_AVAILABLE",
                )
                for name in CORE_LANDMARKS
            ]

        lms = result.pose_landmarks.landmark
        extracted: List[LandmarkPoint] = []
        for name, idx in CORE_LANDMARKS.items():
            lm = lms[idx]
            vis = round(float(lm.visibility), 4) if lm.visibility is not None else None
            tier = classify_visibility(vis)
            if tier == "NOT_AVAILABLE":
                extracted.append(
                    LandmarkPoint(
                        landmark_name=name,
                        x=None,
                        y=None,
                        z=None,
                        visibility=vis,
                        reliability_tier=tier,
                    )
                )
            else:
                extracted.append(
                    LandmarkPoint(
                        landmark_name=name,
                        x=round(float(lm.x), 5),
                        y=round(float(lm.y), 5),
                        z=round(float(lm.z), 5),
                        visibility=vis,
                        reliability_tier=tier,
                    )
                )
        return extracted

    def close(self) -> None:
        self._pose.close()

    def __enter__(self) -> "PoseDetector":
        return self

    def __exit__(self, exc_type, exc_val, exc_tb) -> None:
        self.close()
