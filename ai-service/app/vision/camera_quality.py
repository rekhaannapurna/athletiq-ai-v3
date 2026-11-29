"""Smart Camera Setup Assistant — evaluates measurable recording quality conditions."""

from typing import List
import cv2
import numpy as np

from app.schemas.models import CameraCheckItem, CameraPrecheckResponse
from app.vision.pose_detector import PoseDetector
from app.vision.video_reader import read_sampled_frames


def evaluate_camera_setup(video_path: str, sample_frames: int = 12) -> CameraPrecheckResponse:
    """Evaluate recording quality using measurable OpenCV & MediaPipe signals.

    Never claims to measure conditions that cannot be detected from video pixels/landmarks.
    """
    meta, samples = read_sampled_frames(video_path, max_samples=sample_frames)

    brightness_vals: List[float] = []
    laplacian_vars: List[float] = []
    frame_diffs: List[float] = []
    prev_gray = None

    athlete_detected_frames = 0
    full_body_frames = 0
    occluded_limb_ratios: List[float] = []
    shoulder_torso_ratios: List[float] = []

    with PoseDetector(static_image_mode=True, model_complexity=1) as detector:
        for _, frame in samples:
            gray = cv2.cvtColor(frame, cv2.COLOR_BGR2GRAY)
            brightness_vals.append(float(np.mean(gray)))
            laplacian_vars.append(float(cv2.Laplacian(gray, cv2.CV_64F).var()))
            if prev_gray is not None:
                small_curr = cv2.resize(gray, (160, 90))
                small_prev = cv2.resize(prev_gray, (160, 90))
                diff = float(np.mean(np.abs(small_curr.astype(np.float32) - small_prev.astype(np.float32))))
                frame_diffs.append(diff)
            prev_gray = gray

            lms = detector.detect_frame(frame)
            lm_map = {lm.landmark_name: lm for lm in lms}
            visible = [lm for lm in lms if lm.reliability_tier in ("HIGH", "MEDIUM")]
            if len(visible) >= 6:
                athlete_detected_frames += 1

            required_full_body = [
                "nose", "left_shoulder", "right_shoulder",
                "left_hip", "right_hip", "left_knee", "right_knee",
                "left_ankle", "right_ankle",
            ]
            visible_full = sum(
                1 for k in required_full_body if lm_map[k].reliability_tier in ("HIGH", "MEDIUM")
            )
            if visible_full >= 7:
                full_body_frames += 1

            occluded_count = sum(1 for lm in lms if lm.reliability_tier in ("LOW", "NOT_AVAILABLE"))
            occluded_limb_ratios.append(occluded_count / max(1, len(lms)))

            # Estimate 2D camera angle using shoulder-width to torso-height projection ratio
            ls, rs = lm_map["left_shoulder"], lm_map["right_shoulder"]
            lh, rh = lm_map["left_hip"], lm_map["right_hip"]
            if all(p.x is not None and p.y is not None for p in (ls, rs, lh, rh)):
                shoulder_w = abs(rs.x - ls.x)
                mid_sh_y = (ls.y + rs.y) / 2.0
                mid_hp_y = (lh.y + rh.y) / 2.0
                torso_h = abs(mid_hp_y - mid_sh_y)
                if torso_h > 0.05:
                    shoulder_torso_ratios.append(shoulder_w / torso_h)

    n_samples = len(samples)
    avg_brightness = float(np.mean(brightness_vals))
    avg_sharpness = float(np.mean(laplacian_vars))
    avg_motion_jitter = float(np.mean(frame_diffs)) if frame_diffs else 0.0
    athlete_ratio = athlete_detected_frames / n_samples
    full_body_ratio = full_body_frames / n_samples
    avg_occlusion = float(np.mean(occluded_limb_ratios))

    checks: List[CameraCheckItem] = []

    # 1. Resolution
    if meta.width >= 1280 and meta.height >= 720:
        res_status, res_guidance = "PASS", "HD resolution (720p+) provides crisp joint localization."
    elif meta.width >= 640 and meta.height >= 360:
        res_status, res_guidance = "WARN", "Standard resolution works, but 720p or higher improves ankle/wrist accuracy."
    else:
        res_status, res_guidance = "FAIL", "Resolution is below 640x360; re-record at >= 720p for reliable pose detection."
    checks.append(CameraCheckItem(
        check_key="resolution",
        label="Video Resolution",
        status=res_status,
        measured_value=f"{meta.width}x{meta.height}",
        guidance=res_guidance,
    ))

    # 2. Frame rate
    if meta.fps >= 28:
        fps_status, fps_guidance = "PASS", "Frame rate is adequate for capturing cricket bat swing transitions."
    elif meta.fps >= 20:
        fps_status, fps_guidance = "WARN", "Frame rate is below 30 fps; fast bat/stride frames may show motion blur."
    else:
        fps_status, fps_guidance = "FAIL", "Frame rate is too low (<20 fps) for reliable frame-by-frame movement tracking."
    checks.append(CameraCheckItem(
        check_key="frame_rate",
        label="Frame Rate (FPS)",
        status=fps_status,
        measured_value=f"{meta.fps:.1f} fps",
        guidance=fps_guidance,
    ))

    # 3. Lighting
    if 65 <= avg_brightness <= 205:
        light_status, light_guidance = "PASS", "Lighting luminance is well balanced."
    elif 40 <= avg_brightness < 65 or 205 < avg_brightness <= 225:
        light_status, light_guidance = "WARN", "Lighting is slightly dim or bright; even daylight or floodlighting improves landmark detection."
    else:
        light_status, light_guidance = "FAIL", "Lighting is severely underexposed or overexposed; re-record in evenly lit conditions."
    checks.append(CameraCheckItem(
        check_key="lighting",
        label="Lighting & Exposure",
        status=light_status,
        measured_value=f"Mean luma {avg_brightness:.1f}/255",
        guidance=light_guidance,
    ))

    # 4. Camera Stability / Sharpness
    if avg_sharpness >= 60 and avg_motion_jitter < 28:
        stab_status, stab_guidance = "PASS", "Video frames show acceptable sharpness and camera stability."
    elif avg_sharpness >= 25 and avg_motion_jitter < 45:
        stab_status, stab_guidance = "WARN", "Moderate blur or camera movement detected. Use a tripod or stationary surface."
    else:
        stab_status, stab_guidance = "FAIL", "Excessive blur or camera shake detected. Stabilize the camera on a tripod before recording."
    checks.append(CameraCheckItem(
        check_key="camera_stability",
        label="Camera Stability & Focus",
        status=stab_status,
        measured_value=f"Sharpness {avg_sharpness:.1f}, frame delta {avg_motion_jitter:.1f}",
        guidance=stab_guidance,
    ))

    # 5. Athlete Visibility
    if athlete_ratio >= 0.8:
        ath_status, ath_guidance = "PASS", "Athlete is consistently detected across sampled frames."
    elif athlete_ratio >= 0.45:
        ath_status, ath_guidance = "WARN", "Athlete leaves frame or becomes unclear in several frames."
    else:
        ath_status, ath_guidance = "FAIL", "Athlete could not be reliably detected in most sampled frames."
    checks.append(CameraCheckItem(
        check_key="athlete_visibility",
        label="Athlete Visibility",
        status=ath_status,
        measured_value=f"{round(athlete_ratio * 100)}% of sampled frames",
        guidance=ath_guidance,
    ))

    # 6. Full-body Visibility
    if full_body_ratio >= 0.75:
        fb_status, fb_guidance = "PASS", "Head through ankles remain visible in frame."
    elif full_body_ratio >= 0.4:
        fb_status, fb_guidance = "WARN", "Lower legs or head are occasionally cropped; step camera back 2–3 meters."
    else:
        fb_status, fb_guidance = "FAIL", "Full body is not visible (feet or head cut off). Frame the entire athlete head-to-toe."
    checks.append(CameraCheckItem(
        check_key="full_body_visibility",
        label="Full-Body Framing",
        status=fb_status,
        measured_value=f"{round(full_body_ratio * 100)}% full-body frames",
        guidance=fb_guidance,
    ))

    # 7. Obstruction
    if avg_occlusion <= 0.25:
        obs_status, obs_guidance = "PASS", "Minimal landmark occlusion detected."
    elif avg_occlusion <= 0.5:
        obs_status, obs_guidance = "WARN", "Partial occlusion detected (nets, pads, or side-turned limbs). Affected joints will be flagged."
    else:
        obs_status, obs_guidance = "FAIL", "Heavy occlusion (>50% landmarks unavailable). Remove foreground obstructions like net poles."
    checks.append(CameraCheckItem(
        check_key="obstruction",
        label="Obstruction & Occlusion",
        status=obs_status,
        measured_value=f"{round((1 - avg_occlusion) * 100)}% landmark availability",
        guidance=obs_guidance,
    ))

    # 8. Camera Angle Suitability
    if shoulder_torso_ratios:
        mean_ratio = float(np.mean(shoulder_torso_ratios))
        if mean_ratio < 0.35:
            estimated_angle = "SIDE_ON"
            ang_status, ang_guidance = "PASS", "Side-on profile detected — suitable for front-knee flexion and head-stability analysis."
        elif mean_ratio <= 0.68:
            estimated_angle = "FRONT_OBLIQUE"
            ang_status, ang_guidance = "PASS", "Front-oblique angle detected — balanced visibility for stride, shoulder, and knee proxies."
        else:
            estimated_angle = "FRONT_ON"
            ang_status, ang_guidance = "WARN", "Direct front-on angle detected; front-knee depth is foreshortened, but shoulder/head alignment remain measurable."
    else:
        estimated_angle = "UNCERTAIN"
        ang_status, ang_guidance = "WARN", "Camera angle could not be determined from torso landmarks. Position camera at hip/chest height from side-oblique or front-oblique view."
    checks.append(CameraCheckItem(
        check_key="camera_angle",
        label="Camera Angle Suitability",
        status=ang_status,
        measured_value=estimated_angle,
        guidance=ang_guidance,
    ))

    has_fail = any(c.status == "FAIL" for c in checks)
    has_warn = any(c.status == "WARN" for c in checks)
    if has_fail:
        overall = "NOT_READY"
        is_ready = False
    elif has_warn:
        overall = "READY_WITH_WARNINGS"
        is_ready = True
    else:
        overall = "READY"
        is_ready = True

    limitations = [
        "Camera quality metrics are computed from sampled pixels and 2D pose landmarks (brightness, Laplacian sharpness, frame-to-frame luminance delta, and landmark visibility).",
        "The system cannot directly measure physical camera distance in meters, tripod height, or lens distortion.",
    ]

    return CameraPrecheckResponse(
        is_ready_for_analysis=is_ready,
        overall_status=overall,
        width=meta.width,
        height=meta.height,
        fps=meta.fps,
        duration_sec=meta.duration_sec,
        frame_count=meta.frame_count,
        orientation=meta.orientation,
        estimated_camera_angle=estimated_angle,
        checks=checks,
        limitations=limitations,
    )
