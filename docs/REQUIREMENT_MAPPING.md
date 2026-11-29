# ATHLETIQ AI — Requirement Mapping Matrix (v1.0 + v2.0)

## 1. PRD v1.0 & SRS v1.0 Foundation Mapping

| Req ID | Requirement Summary | Backend / DB | AI Service | Frontend |
|---|---|---|---|---|
| PR-01..04 / FR-01..03 | Registration, Login, JWT, RBAC (`ATHLETE`, `COACH`, `ADMIN`) | `users`, `AuthController`, `JwtFilter`, `AccessGuard` | N/A | `LoginPage`, `RegisterPage`, `AppShell` |
| PR-05 / FR-04 | Athlete profile management | `athlete_profiles`, `UserController` | N/A | `ProfilePage` |
| FR-05 | Sports & Activities (Cricket Batting validated; others configurable) | `sports`, `activities`, `SportController` | `rules/base.py`, `rules/cricket_batting.py` | `NewAnalysisPage`, `SportsActivitiesPage` |
| PR-06..07 / FR-06 | Video upload (MP4/MOV), validation, metadata, consent, private storage | `videos`, `VideoController`, `VideoStorageService` | `vision/video_reader.py` | `NewAnalysisPage` |
| PR-08..13 / FR-07..12 | Async AI processing, MediaPipe pose, angles, annotated video, observations, limitations | `analyses`, `pose_measurements`, `performance_metrics`, `recommendations`, `AnalysisService` | `vision/*`, `measurement/*`, `rules/*` | `AnalysisHistoryPage`, `AnalysisDetailPage` |
| PR-14..16 / FR-13..14 | Dashboard, history, session comparison | `ProgressController`, `ProgressService` | `history/change_lab.py` | `AthleteOverview`, `AnalysisHistoryPage` |
| PR-17 / FR-15 | Downloadable PDF reports | `ReportService` (OpenPDF) | N/A | `ReportsPage`, `AnalysisDetailPage` |
| PR-18..19 / FR-16 | Coach assigned-athlete review & feedback | `coach_assignments`, `coach_feedback`, `CoachController` | N/A | `MyAthletes`, `CoachFeedbackPage` |
| PR-20 / FR-17 | Admin users, assignments, sports, processing monitor | `AdminController` | `/api/v1/health` | `AdminOverview`, `UserManagement`, `CoachAssignments`, `AiProcessingMonitor` |
| PR-21 / FR-18 | Notifications (registration, upload, analysis done/failed, feedback) | `notifications`, `NotificationService` | N/A | Top-bar Notification Drawer |
| PR-22..24 / FR-19 | Privacy, consent tracking, user video & data deletion | `VideoController#deleteVideo`, `UserController#deleteMyData` | N/A | `NewAnalysisPage`, `ProfilePage` |

---

## 2. Innovation Addendum v2.0 Mapping

| Addendum Section | Feature | New DB Tables | Backend Module | AI Service Module | Frontend Page / Component |
|---|---|---|---|---|---|
| **§2** | ATHLETIQ Movement DNA | `athlete_movement_profiles`, `movement_baselines` | `MovementDnaService`, `MovementDnaController` | `history/movement_dna.py` | `MovementDnaPage` (Athlete & Coach) |
| **§3** | AI Technique Change Lab (7-step workflow) | `practice_experiments`, `experiment_focus_areas`, `experiment_results` | `ChangeLabService`, `ChangeLabController` | `history/change_lab.py` | `TechniqueChangeLabPage`, `CoachExperimentsPage` |
| **§4** | AI Performance Replay | `pose_measurements`, `movement_events` | `AnalysisController#getReplayData` | `vision/video_annotator.py`, `measurement/biomechanics.py` | `VideoReplayPlayer` in `AnalysisDetailPage` |
| **§5** | Personal AI Training Companion | `ai_assistant_conversations` | `CompanionService`, `CompanionController` | `assistant/companion.py` | `TrainingCompanionPage` + Dashboard widget |
| **§6** | Technique Confidence Map | `pose_measurements` (visibility + reliability tier) | `AnalysisService#getConfidenceMap` | `measurement/confidence.py` | `ConfidenceSkeletonSVG` |
| **§7** | Smart Camera Setup Assistant | `videos` (quality metadata columns) | `VideoController#precheckCamera` | `vision/camera_quality.py` | Pre-analysis checklist in `NewAnalysisPage` |
| **§8** | AI Practice Experiment Generator & Planner | `experiment_focus_areas`, `practice_drills`, `athlete_drill_progress` | `PracticeService`, `PracticeController` | `recommendations/drill_engine.py` | `PracticePlannerPage` |
| **§9** | Coach Verification Layer | `coach_verifications` | `VerificationService`, `VerificationController` | N/A | `AiVerificationPage` (Coach) + Verification badges (Athlete) |
| **§10** | ATHLETIQ Consistency Index | `athlete_movement_profiles`, `performance_metrics` | `ConsistencyService` | `history/consistency.py` | `MovementDnaPage`, `AthleteOverview` |
| **§11** | Athlete Growth Timeline | `athlete_milestones`, `movement_events` | `TimelineService`, `TimelineController` | N/A | `GrowthTimelinePage` (Athlete & Coach) |
| **§20.A–D** | Scientific Validation, Comparability, AI Accuracy Eval, Reliability | `evaluation_rules`, `ai_evaluation_runs`, `analysis_job_logs` | `EvaluationRuleService`, `AiEvaluationController` | `evaluation/benchmark.py`, `evaluation/reference_dataset.json` | `EvaluationRulesPage`, `AiProcessingMonitor`, `SystemMonitoringPage` |
