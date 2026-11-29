"""OpenCV video validation, metadata extraction, and safe frame reading."""

from dataclasses import dataclass
from pathlib import Path
from typing import List, Tuple
import cv2
import numpy as np


class VideoReadError(Exception):
    """Raised when a video file is missing, unreadable, corrupted, or unsupported."""


@dataclass
class VideoMetadata:
    file_path: str
    width: int
    height: int
    fps: float
    frame_count: int
    duration_sec: float
    orientation: str


def inspect_video(video_path: str) -> VideoMetadata:
    path = Path(video_path)
    if not path.exists() or not path.is_file():
        raise VideoReadError(f"Video file not found: {video_path}")
    if path.stat().st_size == 0:
        raise VideoReadError("Uploaded video file is empty (0 bytes).")

    cap = cv2.VideoCapture(str(path))
    if not cap.isOpened():
        raise VideoReadError("Unable to open video stream. The file may be corrupted or use an unsupported codec.")

    try:
        width = int(cap.get(cv2.CAP_PROP_FRAME_WIDTH) or 0)
        height = int(cap.get(cv2.CAP_PROP_FRAME_HEIGHT) or 0)
        fps = float(cap.get(cv2.CAP_PROP_FPS) or 0.0)
        frame_count = int(cap.get(cv2.CAP_PROP_FRAME_COUNT) or 0)

        # Verify at least one decodable frame
        ok, frame = cap.read()
        if not ok or frame is None or frame.size == 0:
            raise VideoReadError("Video stream contains no readable frames (corrupted or unsupported codec).")

        if width <= 0 or height <= 0:
            height, width = frame.shape[:2]

        # If container header omits frame count, count sequentially up to safety cap
        if frame_count <= 0:
            counted = 1
            while counted < 3000:
                ret, _ = cap.read()
                if not ret:
                    break
                counted += 1
            frame_count = counted

        effective_fps = fps if fps > 0 else 30.0
        duration_sec = round(frame_count / effective_fps, 2)
        orientation = "LANDSCAPE" if width >= height else "PORTRAIT"

        return VideoMetadata(
            file_path=str(path),
            width=width,
            height=height,
            fps=round(fps, 2),
            frame_count=frame_count,
            duration_sec=duration_sec,
            orientation=orientation,
        )
    finally:
        cap.release()


def read_sampled_frames(video_path: str, max_samples: int = 12) -> Tuple[VideoMetadata, List[Tuple[int, np.ndarray]]]:
    meta = inspect_video(video_path)
    cap = cv2.VideoCapture(video_path)
    if not cap.isOpened():
        raise VideoReadError("Failed to reopen video for frame sampling.")

    frames: List[Tuple[int, np.ndarray]] = []
    try:
        indices = np.linspace(0, max(0, meta.frame_count - 1), num=min(max_samples, max(1, meta.frame_count)), dtype=int)
        target_set = sorted(set(int(i) for i in indices))
        target_idx = 0
        frame_idx = 0
        while target_idx < len(target_set):
            ok, frame = cap.read()
            if not ok:
                break
            if frame_idx == target_set[target_idx]:
                frames.append((frame_idx, frame))
                target_idx += 1
            frame_idx += 1
    finally:
        cap.release()

    if not frames:
        raise VideoReadError("Could not extract any frames from the video.")
    return meta, frames
