"""FastAPI entry point for the ATHLETIQ AI Processing Service."""

import time
from typing import Dict, Any, List
import cv2
import numpy as np
from fastapi import FastAPI, HTTPException, Request
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse
from pydantic import BaseModel

from app.assistant.companion import answer_athlete_question
from app.config import DEFAULT_CRICKET_BATTING_RULES, STANDARD_LIMITATIONS
from app.evaluation.benchmark import run_benchmark
from app.history.change_lab import compare_experiment_sessions
from app.history.consistency import compute_multi_metric_consistency
from app.history.movement_dna import build_movement_dna
from app.history.recovery import assess_strain_and_recovery
from app.measurement.biomechanics import aggregate_cricket_metrics, compute_frame_measurements
from app.measurement.confidence import build_confidence_map
from app.recommendations.drill_engine import VERIFIED_DRILL_LIBRARY, generate_practice_plan
from app.rules.cricket_batting import CricketBattingEvaluator
from app.schemas.models import (
    AnalyzeVideoRequest,
    AnalyzeVideoResponse,
    CameraPrecheckRequest,
    CameraPrecheckResponse,
    CompanionQueryRequest,
    CompareSessionsRequest,
    FrameMeasurement,
)
from app.vision.camera_quality import evaluate_camera_setup
from app.vision.pose_detector import PoseDetector
from app.vision.video_annotator import write_annotated_video
from app.vision.video_reader import VideoReadError, inspect_video


app = FastAPI(
    title="ATHLETIQ AI Processing Service",
    version="2.0.0",
    description="Modular computer vision, movement measurement, cricket batting evaluation, and longitudinal analytics service.",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)


@app.exception_handler(Exception)
async def global_json_exception_handler(request: Request, exc: Exception) -> JSONResponse:
    return JSONResponse(
        status_code=500,
        media_type="application/json",
        content={"status": "FAILED", "detail": f"AI processing error: {exc}"},
    )


@app.get("/api/v1/health")
def health_check() -> Dict[str, Any]:
    return {
        "status": "UP",
        "service": "athletiq-ai-service",
        "version": "2.0.0",
        "supported_implemented_activities": ["Cricket Batting"],
    }


@app.post("/api/v1/camera/precheck", response_model=CameraPrecheckResponse)
def precheck_camera(req: CameraPrecheckRequest) -> CameraPrecheckResponse:
    try:
        return evaluate_camera_setup(req.video_path, sample_frames=req.sample_frames)
    except VideoReadError as exc:
        raise HTTPException(status_code=400, detail=str(exc)) from exc
    except Exception as exc:
        raise HTTPException(status_code=500, detail=f"Camera quality pre-check failed: {exc}") from exc


@app.post("/api/v1/analyze", response_model=AnalyzeVideoResponse)
def analyze_video(req: AnalyzeVideoRequest) -> AnalyzeVideoResponse:
    started = time.perf_counter()

    if req.activity.lower() != "cricket batting":
        raise HTTPException(
            status_code=400,
            detail=f"Activity '{req.activity}' is configured as a future module. Only 'Cricket Batting' is implemented and validated.",
        )

    try:
        meta = inspect_video(req.video_path)
        camera_quality = evaluate_camera_setup(req.video_path, sample_frames=10)
    except VideoReadError as exc:
        elapsed = int((time.perf_counter() - started) * 1000)
        raise HTTPException(status_code=400, detail=f"Invalid or unreadable video ({elapsed} ms): {exc}") from exc

    cap = cv2.VideoCapture(req.video_path)
    frames: List[FrameMeasurement] = []
    effective_fps = meta.fps if meta.fps > 0 else 25.0
    effective_step = req.sample_step
    if meta.frame_count > 240:
        effective_step = max(req.sample_step, min(4, meta.frame_count // 180))

    try:
        with PoseDetector(static_image_mode=False, model_complexity=1) as detector:
            frame_idx = 0
            while True:
                ok, frame = cap.read()
                if not ok:
                    break
                if frame_idx % effective_step == 0:
                    lms = detector.detect_frame(frame)
                    ts = frame_idx / effective_fps
                    frames.append(compute_frame_measurements(frame_idx, ts, lms))
                frame_idx += 1
    finally:
        cap.release()

    if not frames:
        raise HTTPException(status_code=422, detail="No frames could be extracted for pose analysis.")

    metrics, events, series_map = aggregate_cricket_metrics(frames, dominant_hand=req.dominant_hand)
    confidence_map = build_confidence_map(frames)

    evaluator = CricketBattingEvaluator()
    active_rules = evaluator.get_active_rules(req.custom_thresholds)
    observations = evaluator.evaluate(metrics, req.custom_thresholds)
    consistency_index = compute_multi_metric_consistency(series_map)

    annotated_path = write_annotated_video(
        source_video_path=req.video_path,
        output_video_path=req.annotated_output_path,
        frame_measurements=frames,
        fps=effective_fps,
        width=meta.width,
        height=meta.height,
    )

    reliable_confs = [m.confidence for m in metrics if m.confidence is not None and m.is_reliable]
    overall_conf = round(float(np.mean(reliable_confs)), 3) if reliable_confs else None

    confirmed_focus = [o.metric_name for o in observations if o.category == "FOCUS_OPPORTUNITY"]
    summary = (
        f"Analyzed {len(frames)} frames ({meta.duration_sec:.1f}s @ {effective_fps:.1f} fps, {camera_quality.estimated_camera_angle}). "
        + (
            f"Identified {len(confirmed_focus)} focus area(s) outside configurable reference bands: {', '.join(confirmed_focus)}."
            if confirmed_focus
            else "All reliably measured cricket batting metrics fell within configurable reference bands."
        )
    )

    elapsed_ms = int((time.perf_counter() - started) * 1000)

    return AnalyzeVideoResponse(
        analysis_id=req.analysis_id,
        status="COMPLETED",
        processing_time_ms=elapsed_ms,
        video_metadata={
            "width": meta.width,
            "height": meta.height,
            "fps": meta.fps,
            "duration_sec": meta.duration_sec,
            "frame_count": meta.frame_count,
            "orientation": meta.orientation,
            "camera_angle": camera_quality.estimated_camera_angle,
        },
        camera_quality=camera_quality,
        summary=summary,
        overall_confidence=overall_conf,
        metrics=metrics,
        observations=observations,
        movement_events=events,
        confidence_map=confidence_map,
        frames=frames,
        consistency_index=consistency_index,
        rule_snapshot=active_rules,
        limitations=STANDARD_LIMITATIONS + camera_quality.limitations,
        annotated_video_path=annotated_path,
    )


@app.post("/api/v1/compare")
def compare_sessions(req: CompareSessionsRequest) -> Dict[str, Any]:
    return compare_experiment_sessions(
        baseline_meta=req.baseline_video_meta,
        followup_meta=req.followup_video_meta,
        baseline_metrics=req.baseline_metrics,
        followup_metrics=req.followup_metrics,
        target_metric_name=req.target_metric_name,
    )


class MovementDnaRequest(BaseModel):
    sessions: List[Dict[str, Any]]


@app.post("/api/v1/movement-dna")
def compute_movement_dna(req: MovementDnaRequest) -> Dict[str, Any]:
    return build_movement_dna(req.sessions)


@app.get("/api/v1/drills/{focus_area_key}")
def get_practice_plan(focus_area_key: str) -> Dict[str, Any]:
    try:
        return generate_practice_plan(focus_area_key)
    except ValueError as exc:
        raise HTTPException(status_code=404, detail=str(exc)) from exc


@app.get("/api/v1/drills")
def list_all_drills() -> Dict[str, Any]:
    return {"focus_areas": VERIFIED_DRILL_LIBRARY, "rules": DEFAULT_CRICKET_BATTING_RULES}


@app.post("/api/v1/assistant/query")
def query_companion(req: CompanionQueryRequest) -> Dict[str, Any]:
    return answer_athlete_question(
        athlete_name=req.athlete_name,
        question=req.question,
        analyses=req.analyses,
        movement_dna=req.movement_dna,
        active_experiments=req.active_experiments,
        verified_rules=req.verified_rules or DEFAULT_CRICKET_BATTING_RULES,
        drill_library=req.drill_library,
    )


class BenchmarkRequest(BaseModel):
    video_paths: List[str] = []


@app.post("/api/v1/evaluate/benchmark")
def evaluate_ai_benchmark(req: BenchmarkRequest) -> Dict[str, Any]:
    return run_benchmark(req.video_paths)


class RecoveryAssessRequest(BaseModel):
    latest_metrics: List[Dict[str, Any]] = []
    load_logs: List[Dict[str, Any]] = []


@app.post("/api/v1/recovery/assess")
def assess_recovery(req: RecoveryAssessRequest) -> Dict[str, Any]:
    return assess_strain_and_recovery(req.latest_metrics, req.load_logs)
