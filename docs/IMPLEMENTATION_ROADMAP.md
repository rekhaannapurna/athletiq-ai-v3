# ATHLETIQ AI v2.0 — Implementation Roadmap

## Priority 1: Core Vision, Camera Readiness, Confidence & Replay
1. **Python AI Service Skeleton & Modular Vision Pipeline**
   - `vision/video_reader.py`: Safe OpenCV decoding, metadata extraction (FPS, resolution, duration, codec/corruption detection).
   - `vision/camera_quality.py`: Smart Camera Setup Assistant evaluating brightness/lighting, blur/camera stability proxy, resolution, FPS, full-body landmark presence, obstruction ratio, and camera angle suitability (never fabricating unmeasurable conditions).
   - `vision/pose_detector.py`: MediaPipe Pose detection extracting landmarks + visibility scores.
   - `measurement/geometry.py` & `measurement/confidence.py`: Vector angle math with cosine clamping, `HIGH`/`MEDIUM`/`LOW`/`NOT_AVAILABLE` classification, Technique Confidence Map payload.
   - `vision/video_annotator.py`: Render confidence-colored skeleton overlay + joint angles into annotated MP4.
2. **Backend Processing Reliability & Replay API**
   - Async job executor, duplicate job prevention, retry mechanism, progress percentage, `analysis_job_logs` failure preservation.
   - Authorized streaming endpoints for original & annotated videos + frame-by-frame pose & `movement_events` JSON.
3. **Frontend Priority 1 UI**
   - `NewAnalysisPage` with Smart Camera Setup Assistant pre-check & explicit processing consent.
   - `AnalysisDetailPage` with **AI Performance Replay** (frame-by-frame step, slow-mo 0.25x/0.5x/1x, original vs annotated toggle, synced skeleton overlay, clickable joint angle inspection, movement events) and **Technique Confidence Map** (interactive SVG skeleton).

## Priority 2: Longitudinal Movement DNA, Consistency Index & Growth Timeline
1. **AI History & Consistency Modules**
   - `history/consistency.py`: Mean, SD, Range, CV, Sample Size, documented CI formula.
   - `history/movement_dna.py`: Historical signature aggregation ignoring missing values (never 0).
2. **Backend Services**
   - `MovementDnaService`, `ConsistencyService`, `TimelineService` + milestone auto-recording.
3. **Frontend Priority 2 UI**
   - `MovementDnaPage` (interactive Recharts trend visualizations, reliability badges, consistency metrics).
   - `GrowthTimelinePage` (chronological milestone & event explorer opening linked reports).

## Priority 3: Signature Feature — AI Technique Change Lab & Practice Engine
1. **AI Rules, Drill Engine & Comparability**
   - `rules/cricket_batting.py` + `recommendations/drill_engine.py` (strictly validated observation -> rule -> objective -> drill mappings).
   - `history/change_lab.py` (video comparability validator + baseline vs follow-up diff + 4-state non-causal result classifier).
2. **Backend Services**
   - `ChangeLabService` (7-step workflow), `PracticeService` (calendar, daily checklist, drill completion logs).
3. **Frontend Priority 3 UI**
   - `TechniqueChangeLabPage` (7-step wizard + side-by-side before/after video & metric comparison).
   - `PracticePlannerPage` (daily checklist, calendar view, drill progress history).

## Priority 4: Coach Verification Layer, Personal AI Companion & Validation Suite
1. **Coach Verification & Grounded AI Companion**
   - `VerificationService` (`CONFIRMED`, `NEEDS_CORRECTION`, `NOT_APPLICABLE`, `ADDITIONAL_OBSERVATION`).
   - `assistant/companion.py` + `CompanionService` (strictly athlete-scoped retrieval, session/metric citations, uncertainty disclosure, no medical advice).
2. **AI Accuracy Evaluation Module (§20.C)**
   - `evaluation/benchmark.py` + `reference_dataset.json` measuring landmark availability, visibility, joint-angle MAE against labelled reference frames, processing success rate, latency, and failure rate.
3. **Full Role Dashboards, PDF Reports & End-to-End Verification**
   - Athlete, Coach, and Admin complete navigation & views.
   - Automated unit, integration, security, AI accuracy, and E2E workflow tests.
