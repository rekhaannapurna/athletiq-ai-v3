"""Pydantic contracts for the ATHLETIQ AI FastAPI microservice."""

from typing import Dict, List, Optional, Any
from pydantic import BaseModel, Field


class CameraPrecheckRequest(BaseModel):
    video_path: Optional[str] = None
    video_url: Optional[str] = None
    sample_frames: int = Field(default=12, ge=3, le=40)


class CameraCheckItem(BaseModel):
    check_key: str
    label: str
    status: str  # PASS, WARN, FAIL
    measured_value: str
    guidance: str
    measurable: bool = True


class CameraPrecheckResponse(BaseModel):
    is_ready_for_analysis: bool
    overall_status: str  # READY, READY_WITH_WARNINGS, NOT_READY
    width: int
    height: int
    fps: float
    duration_sec: float
    frame_count: int
    orientation: str
    estimated_camera_angle: str
    checks: List[CameraCheckItem]
    limitations: List[str]


class AnalyzeVideoRequest(BaseModel):
    analysis_id: int
    video_path: Optional[str] = None
    video_url: Optional[str] = None
    annotated_output_path: Optional[str] = None
    annotated_upload_url: Optional[str] = None
    annotated_output_key: Optional[str] = None
    sport: str = "Cricket"
    activity: str = "Cricket Batting"
    dominant_hand: str = "RIGHT"
    custom_thresholds: Optional[Dict[str, Dict[str, float]]] = None
    sample_step: int = Field(default=1, ge=1, le=5)


class LandmarkPoint(BaseModel):
    landmark_name: str
    x: Optional[float] = None
    y: Optional[float] = None
    z: Optional[float] = None
    visibility: Optional[float] = None
    reliability_tier: str  # HIGH, MEDIUM, LOW, NOT_AVAILABLE


class FrameMeasurement(BaseModel):
    frame_number: int
    timestamp_sec: float
    landmarks: List[LandmarkPoint]
    joint_angles: Dict[str, Optional[float]]
    joint_confidence: Dict[str, str]


class MetricResult(BaseModel):
    metric_name: str
    metric_label: str
    metric_value: Optional[float]
    unit: str
    confidence: Optional[float]
    sample_size: int
    is_reliable: bool
    formula_ref: str


class ObservationResult(BaseModel):
    observation_key: str
    metric_name: str
    observed_result: str
    rule_reference: str
    recommendation_text: str
    category: str
    confidence: Optional[float]
    is_confirmed: bool
    focus_area_key: Optional[str] = None


class MovementEventResult(BaseModel):
    event_type: str
    label: str
    frame_number: int
    timestamp_sec: float
    description: str
    confidence: Optional[float] = None


class ConfidenceMapLandmark(BaseModel):
    landmark_name: str
    avg_visibility: Optional[float]
    reliability_tier: str
    sample_count: int
    associated_frame: Optional[int]
    sample_x: Optional[float]
    sample_y: Optional[float]
    relevant_joints: List[str]
    reliability_explanation: str


class AnalyzeVideoResponse(BaseModel):
    analysis_id: int
    status: str  # COMPLETED or FAILED
    processing_time_ms: int
    video_metadata: Dict[str, Any]
    camera_quality: CameraPrecheckResponse
    summary: str
    overall_confidence: Optional[float]
    metrics: List[MetricResult]
    observations: List[ObservationResult]
    movement_events: List[MovementEventResult]
    confidence_map: List[ConfidenceMapLandmark]
    frames: List[FrameMeasurement]
    consistency_index: Dict[str, Any]
    rule_snapshot: Dict[str, Any]
    limitations: List[str]
    annotated_video_path: Optional[str] = None
    error_message: Optional[str] = None


class CompareSessionsRequest(BaseModel):
    baseline_video_meta: Dict[str, Any]
    followup_video_meta: Dict[str, Any]
    baseline_metrics: Dict[str, Dict[str, Any]]
    followup_metrics: Dict[str, Dict[str, Any]]
    focus_area_key: str
    target_metric_name: str


class CompanionQueryRequest(BaseModel):
    athlete_name: str
    question: str
    analyses: List[Dict[str, Any]] = []
    movement_dna: Optional[Dict[str, Any]] = None
    active_experiments: List[Dict[str, Any]] = []
    verified_rules: Dict[str, Any] = {}
    drill_library: List[Dict[str, Any]] = []
