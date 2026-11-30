"""Comprehensive pytest suite for ATHLETIQ AI microservice."""

from pathlib import Path
import cv2
import numpy as np
import pytest
from fastapi.testclient import TestClient

from app.assistant.companion import answer_athlete_question
from app.evaluation.benchmark import evaluate_reference_angles
from app.history.change_lab import compare_experiment_sessions
from app.history.consistency import compute_series_consistency
from app.history.movement_dna import build_movement_dna
from app.history.recovery import assess_strain_and_recovery
from app.main import app
from app.measurement.confidence import classify_visibility
from app.measurement.geometry import calculate_joint_angle
from app.recommendations.drill_engine import generate_practice_plan
from app.rules.cricket_batting import CricketBattingEvaluator
from app.schemas.models import MetricResult


def _create_test_video(path: Path, width: int = 640, height: int = 480, fps: int = 30, frames: int = 20) -> str:
    fourcc = cv2.VideoWriter_fourcc(*"mp4v")
    writer = cv2.VideoWriter(str(path), fourcc, float(fps), (width, height))
    for i in range(frames):
        img = np.full((height, width, 3), 130, dtype=np.uint8)
        # Draw a crisp human-like silhouette / stick figure so sharpness and frames are valid
        cx = width // 2
        cv2.circle(img, (cx, 100), 22, (30, 30, 30), -1)
        cv2.line(img, (cx, 122), (cx, 250), (30, 30, 30), 8)
        cv2.line(img, (cx - 45, 150), (cx + 45, 150), (30, 30, 30), 6)
        cv2.line(img, (cx - 25, 250), (cx - 35 - (i % 5), 390), (30, 30, 30), 8)
        cv2.line(img, (cx + 25, 250), (cx + 35, 390), (30, 30, 30), 8)
        writer.write(img)
    writer.release()
    return str(path)


def test_joint_angle_known_coordinates():
    assert calculate_joint_angle((0.4, 0.3), (0.4, 0.6), (0.7, 0.6)) == pytest.approx(90.0, abs=0.01)
    assert calculate_joint_angle((0.5, 0.2), (0.5, 0.5), (0.5, 0.8)) == pytest.approx(180.0, abs=0.01)
    assert calculate_joint_angle((0.5, 0.3), (0.5, 0.6), (0.712132, 0.812132)) == pytest.approx(135.0, abs=0.05)
    assert calculate_joint_angle((0.0, 0.0), (0.0, 0.0), (1.0, 0.0)) is None


def test_confidence_classification_tiers():
    assert classify_visibility(None) == "NOT_AVAILABLE"
    assert classify_visibility(0.1) == "NOT_AVAILABLE"
    assert classify_visibility(0.35) == "LOW"
    assert classify_visibility(0.60) == "MEDIUM"
    assert classify_visibility(0.85) == "HIGH"


def test_consistency_index_calculations():
    res = compute_series_consistency("front_knee_angle", [140.0, 145.0, 150.0, 145.0])
    assert res["sample_size"] == 4
    assert res["mean"] == pytest.approx(145.0, abs=0.01)
    assert res["range"] == pytest.approx(10.0, abs=0.01)
    assert res["std_dev"] > 0
    assert res["cv_percent"] is not None
    assert "does NOT equal" in res["disclaimer"]

    insuff = compute_series_consistency("front_knee_angle", [140.0])
    assert insuff["status"] == "INSUFFICIENT_DATA"


def test_movement_dna_never_treats_missing_as_zero():
    dna = build_movement_dna([
        {"analysis_id": 1, "completed_at": "2026-11-01", "metrics": [
            {"metric_name": "front_knee_angle", "metric_value": 144.0, "confidence": 0.9, "is_reliable": True},
            {"metric_name": "head_position_variation", "metric_value": None, "confidence": 0.2, "is_reliable": False},
        ]},
        {"analysis_id": 2, "completed_at": "2026-11-05", "metrics": [
            {"metric_name": "front_knee_angle", "metric_value": 148.0, "confidence": 0.88, "is_reliable": True},
        ]},
    ])
    assert dna["completed_session_count"] == 2
    assert dna["signature"]["head_position_variation"]["latest_value"] is None
    assert dna["signature"]["front_knee_angle"]["latest_value"] == 148.0
    assert "not biometric" in dna["disclaimer"].lower() or "not a scientifically validated" in dna["disclaimer"].lower()


def test_change_lab_comparability_and_outcomes():
    incomparable = compare_experiment_sessions(
        baseline_meta={"orientation": "LANDSCAPE", "camera_angle": "SIDE_ON", "fps": 30, "width": 1280},
        followup_meta={"orientation": "PORTRAIT", "camera_angle": "FRONT_ON", "fps": 30, "width": 720},
        baseline_metrics={"knee_angle_variation": {"metric_value": 20.0, "unit": "degrees", "confidence": 0.9, "is_reliable": True}},
        followup_metrics={"knee_angle_variation": {"metric_value": 10.0, "unit": "degrees", "confidence": 0.9, "is_reliable": True}},
        target_metric_name="knee_angle_variation",
    )
    assert incomparable["outcome"] == "VIDEOS_NOT_COMPARABLE"

    insufficient = compare_experiment_sessions(
        baseline_meta={"orientation": "LANDSCAPE", "camera_angle": "SIDE_ON", "fps": 30, "width": 1280},
        followup_meta={"orientation": "LANDSCAPE", "camera_angle": "SIDE_ON", "fps": 30, "width": 1280},
        baseline_metrics={"knee_angle_variation": {"metric_value": 20.0, "unit": "degrees", "confidence": 0.9, "is_reliable": True}},
        followup_metrics={"knee_angle_variation": {"metric_value": None, "unit": "degrees", "confidence": 0.2, "is_reliable": False}},
        target_metric_name="knee_angle_variation",
    )
    assert insufficient["outcome"] == "INCONCLUSIVE_INSUFFICIENT_DATA"

    observed = compare_experiment_sessions(
        baseline_meta={"orientation": "LANDSCAPE", "camera_angle": "SIDE_ON", "fps": 30, "width": 1280},
        followup_meta={"orientation": "LANDSCAPE", "camera_angle": "SIDE_ON", "fps": 30, "width": 1280},
        baseline_metrics={"knee_angle_variation": {"metric_value": 22.0, "unit": "degrees", "confidence": 0.9, "is_reliable": True}},
        followup_metrics={"knee_angle_variation": {"metric_value": 12.0, "unit": "degrees", "confidence": 0.89, "is_reliable": True}},
        target_metric_name="knee_angle_variation",
    )
    assert observed["outcome"] == "MEASURABLE_CHANGE_OBSERVED"
    assert observed["absolute_difference"] == -10.0
    assert "not scientific proof of causation" in observed["summary"]


def test_cricket_rules_and_verified_drills():
    evaluator = CricketBattingEvaluator()
    metrics = [
        MetricResult(
            metric_name="knee_angle_variation",
            metric_label="Knee Angle Variation (SD)",
            metric_value=24.5,
            unit="degrees",
            confidence=0.88,
            sample_size=12,
            is_reliable=True,
            formula_ref="SD",
        )
    ]
    obs = evaluator.evaluate(metrics)
    knee_obs = next(o for o in obs if o.metric_name == "knee_angle_variation")
    assert knee_obs.category == "FOCUS_OPPORTUNITY"
    plan = generate_practice_plan(knee_obs.focus_area_key)
    assert len(plan["drills"]) >= 1


def test_companion_grounding_and_medical_guardrail():
    med = answer_athlete_question("Aarav", "Will my knee pain cause a ligament injury?", [], None, [], {}, [])
    assert "cannot provide medical advice" in med["answer"].lower()

    grounded = answer_athlete_question(
        "Aarav",
        "Why is my knee-angle variation high?",
        analyses=[{
            "analysis_id": 42,
            "status": "COMPLETED",
            "metrics": [{
                "metric_name": "knee_angle_variation",
                "metric_label": "Knee Angle Variation (SD)",
                "metric_value": 21.4,
                "unit": "degrees",
                "confidence": 0.91,
                "sample_size": 18,
                "is_reliable": True,
            }],
            "observations": [{
                "metric_name": "knee_angle_variation",
                "observed_result": "Measured above reference band.",
                "category": "FOCUS_OPPORTUNITY",
            }],
        }],
        movement_dna=None,
        active_experiments=[],
        verified_rules={"knee_angle_variation": {"target_min": 0.0, "target_max": 16.0}},
        drill_library=[],
    )
    assert "Session #42" in grounded["answer"]
    assert "21.4" in grounded["answer"]


def test_reference_angle_benchmark_mae():
    res = evaluate_reference_angles()
    assert res["case_count"] == 5
    assert res["joint_angle_mae_deg"] < 0.01


def test_fastapi_endpoints_camera_precheck_and_analyze(tmp_path: Path):
    client = TestClient(app)
    assert client.get("/api/v1/health").status_code == 200

    vid = _create_test_video(tmp_path / "sample.mp4")
    pre = client.post("/api/v1/camera/precheck", json={"video_path": vid, "sample_frames": 5})
    assert pre.status_code == 200
    body = pre.json()
    assert body["width"] == 640
    assert len(body["checks"]) == 8

    out_vid = str(tmp_path / "annotated.mp4")
    ana = client.post(
        "/api/v1/analyze",
        json={
            "analysis_id": 101,
            "video_path": vid,
            "annotated_output_path": out_vid,
            "sport": "Cricket",
            "activity": "Cricket Batting",
            "sample_step": 2,
        },
    )
    assert ana.status_code == 200
    res = ana.json()
    assert res["status"] == "COMPLETED"
    assert Path(out_vid).exists()
    assert len(res["confidence_map"]) == 13
    assert len(res["limitations"]) >= 4

    bad = client.post("/api/v1/camera/precheck", json={"video_path": str(tmp_path / "missing.mp4")})
    assert bad.status_code == 400


def test_recovery_strain_indicators_non_diagnostic():
    res = assess_strain_and_recovery(
        latest_metrics=[
            {"metric_name": "knee_angle_variation", "metric_value": 24.0, "is_reliable": True},
            {"metric_name": "shoulder_alignment_angle", "metric_value": 10.0, "is_reliable": True},
        ],
        load_logs=[
            {"rpe_score": 8, "duration_minutes": 120, "soreness_level": 4, "fatigue_level": 4, "sleep_hours": 6.5}
        ],
    )
    assert res["overall_strain_level"] == "ELEVATED"
    assert len(res["recovery_guidance"]) >= 1
    assert "not a medical diagnosis" in res["disclaimer"].lower()


def test_internal_secret_guard_and_health_open(monkeypatch):
    client = TestClient(app)
    monkeypatch.setenv("AI_SERVICE_SHARED_SECRET", "top-secret-test-key")
    assert client.get("/health").status_code == 200
    assert client.get("/api/v1/health").status_code == 200

    unauth = client.post("/api/v1/camera/precheck", json={"video_path": "missing.mp4"})
    assert unauth.status_code == 401

    wrong = client.post(
        "/api/v1/camera/precheck",
        headers={"X-Internal-Secret": "wrong"},
        json={"video_path": "missing.mp4"},
    )
    assert wrong.status_code == 401


def test_presigned_url_analyze_roundtrip(tmp_path: Path, monkeypatch):
    import app.main as main_mod

    src_video = Path(_create_test_video(tmp_path / "cloud_src.mp4", frames=12))
    video_bytes = src_video.read_bytes()
    uploaded: dict[str, bytes] = {}

    class _MockStreamResp:
        def __enter__(self):
            return self

        def __exit__(self, *args):
            return False

        def raise_for_status(self):
            return None

        def iter_bytes(self, chunk_size=65536):
            yield video_bytes

    class _MockPutResp:
        def raise_for_status(self):
            return None

    monkeypatch.setattr(main_mod.httpx, "stream", lambda *a, **kw: _MockStreamResp())

    def fake_put(url, content=None, headers=None, timeout=None):
        uploaded["url"] = url
        uploaded["bytes"] = content
        uploaded["content_type"] = (headers or {}).get("Content-Type")
        return _MockPutResp()

    monkeypatch.setattr(main_mod.httpx, "put", fake_put)

    client = TestClient(app)
    resp = client.post(
        "/api/v1/analyze",
        json={
            "analysis_id": 202,
            "video_url": "https://r2.example.com/videos/clip.mp4?X-Amz-Signature=abc",
            "annotated_upload_url": "https://r2.example.com/annotated/out.mp4?X-Amz-Signature=xyz",
            "annotated_output_key": "annotated/annotated_202_1.mp4",
            "sport": "Cricket",
            "activity": "Cricket Batting",
            "sample_step": 2,
        },
    )
    assert resp.status_code == 200
    body = resp.json()
    assert body["status"] == "COMPLETED"
    assert body["annotated_video_path"] == "annotated/annotated_202_1.mp4"
    assert uploaded["url"].startswith("https://r2.example.com/annotated/out.mp4")
    assert uploaded["content_type"] == "video/mp4"
    assert len(uploaded["bytes"]) > 500
