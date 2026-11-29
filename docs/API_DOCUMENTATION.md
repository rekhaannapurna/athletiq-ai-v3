# ATHLETIQ AI v2.0 — REST API Documentation

## 1. Backend Application API (`http://localhost:8080/api`)

All endpoints except `/auth/register`, `/auth/login`, `/health`, `/actuator/health`, and `GET /sports/**` require `Authorization: Bearer <jwt>`.

### Authentication & Profile
| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/auth/register` | Public | Register `ATHLETE` or `COACH` (rejects duplicate email with `409`) |
| `POST` | `/api/auth/login` | Public | Authenticate and receive JWT + profile IDs |
| `POST` | `/api/auth/logout` | Authenticated | Invalidate current JWT |
| `GET` | `/api/users/profile` | Authenticated | Get current user + athlete/coach profile |
| `PUT` | `/api/users/profile` | Authenticated | Update personal profile and consent |
| `DELETE` | `/api/users/me/data` | `ATHLETE` | Delete all uploaded videos and associated records |
| `GET` | `/api/notifications` | Authenticated | List user notifications |
| `POST` | `/api/notifications/{id}/read` | Authenticated | Mark notification as read |

### Sports, Videos & Core Analysis (v1.0 + Priority 1)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/sports` | Public | List active sports |
| `GET` | `/api/sports/{sportId}/activities` | Public | List activities for a sport (indicates `isImplemented`) |
| `POST` | `/api/videos/upload` | `ATHLETE` | Multipart MP4/MOV upload (`file`, `consentAccepted=true`) + Smart Camera precheck |
| `POST` | `/api/videos/{videoId}/precheck` | Owner/Coach/Admin | Re-run Smart Camera Setup Assistant checks |
| `GET` | `/api/videos` | Owner/Assigned Coach | List athlete videos |
| `GET` | `/api/videos/{videoId}/stream?annotated=false&token=...` | Owner/Assigned Coach | Stream private original or annotated MP4 |
| `DELETE` | `/api/videos/{videoId}` | Owner/Admin | Delete video and associated analysis |
| `POST` | `/api/analysis/start/{videoId}?activityId=1` | Owner/Admin | Queue async AI processing (deduplicates active jobs) |
| `GET` | `/api/analysis/{analysisId}/status` | Owner/Assigned Coach | Poll status (`QUEUED`, `PROCESSING`, `COMPLETED`, `FAILED`) & progress |
| `GET` | `/api/analysis/{analysisId}/results` | Owner/Assigned Coach | Full metrics, observations, Confidence Map, coach verifications, limitations |
| `GET` | `/api/analysis/{analysisId}/replay` | Owner/Assigned Coach | Frame-by-frame landmarks, joint angles & timestamped movement events |
| `GET` | `/api/analysis/history` | Owner/Assigned Coach | List historical analyses |

### Progress, Reports & v2.0 Intelligence Modules
| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/progress/summary` | Owner/Assigned Coach | Dashboard summary counts & recent sessions |
| `GET` | `/api/progress/history` | Owner/Assigned Coach | Chronological reliable metrics |
| `GET` | `/api/progress/compare?baselineAnalysisId=&currentAnalysisId=` | Owner/Assigned Coach | Direct two-session delta calculation |
| `GET` | `/api/reports/{reportId}/download` | Owner/Assigned Coach | Download PDF performance report |
| `GET` | `/api/movement-dna` | Owner/Assigned Coach | Longitudinal Movement DNA signature + Consistency Index |
| `GET` | `/api/timeline` | Owner/Assigned Coach | Athlete Growth Timeline milestones |
| `GET` | `/api/change-lab/focus-areas` | Authenticated | Supported Change Lab focus areas |
| `POST` | `/api/change-lab/experiments` | `ATHLETE` | Create practice experiment from completed baseline |
| `GET` | `/api/change-lab/experiments` | Owner/Assigned Coach | List experiments with drills & results |
| `POST` | `/api/change-lab/experiments/{id}/evaluate` | Owner/Assigned Coach | Evaluate follow-up session comparability & deltas |
| `GET` | `/api/practice/drills` | Authenticated | Verified drill library |
| `GET` | `/api/practice/planner` | Owner/Assigned Coach | Daily checklist, calendar summary, drill history |
| `POST` | `/api/practice/log` | `ATHLETE` | Log completed drill sets, reps, duration & notes |
| `POST` | `/api/companion/ask` | `ATHLETE` | Grounded Q&A backed by authorized DB records |
| `GET` | `/api/companion/history` | `ATHLETE` | Past companion conversations & citations |
| `GET` | `/api/recovery/status` | Owner/Assigned Coach | Non-diagnostic biomechanical strain indicators & recovery guidance |
| `POST` | `/api/recovery/check-in` | `ATHLETE` | Log daily RPE, duration, soreness, fatigue & sleep hours |

### Coach & Admin Endpoints
| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/coach/athletes` | `COACH` / `ADMIN` | List assigned athletes |
| `POST` | `/api/coach/feedback` | `COACH` / `ADMIN` | Submit contextual coaching feedback |
| `POST` | `/api/coach/verifications` | `COACH` / `ADMIN` | Submit independent verification (`CONFIRMED`, `NEEDS_CORRECTION`, `NOT_APPLICABLE`, `ADDITIONAL_OBSERVATION`) |
| `GET` | `/api/coach/verifications?athleteId=` | Owner/Assigned Coach | List verifications for athlete |
| `GET` | `/api/admin/users` | `ADMIN` | List all platform users |
| `PATCH` | `/api/admin/users/{userId}/status` | `ADMIN` | Activate or deactivate user |
| `GET/POST/DELETE` | `/api/admin/assignments` | `ADMIN` | Manage coach-athlete pairings |
| `POST` | `/api/admin/sports`, `/api/admin/activities` | `ADMIN` | Configure sports & activity modules |
| `GET/PUT` | `/api/admin/rules` | `ADMIN` | View & update configurable threshold rules |
| `GET` | `/api/admin/monitoring` | `ADMIN` | Processing job logs, AI service status & evaluation runs |
| `POST` | `/api/admin/evaluation/run` | `ADMIN` | Trigger AI reference MAE & video benchmark |

---

## 2. Python AI Microservice API (`http://localhost:8001/api/v1`)
- `GET /api/v1/health` — Service health & implemented activity modules
- `POST /api/v1/camera/precheck` — Smart Camera Setup Assistant (8 measurable checks)
- `POST /api/v1/analyze` — Full pose estimation, joint angles, cricket batting rules, annotated MP4 generation
- `POST /api/v1/compare` — Video comparability & baseline vs follow-up comparison
- `POST /api/v1/movement-dna` — Longitudinal Movement DNA aggregation
- `GET /api/v1/drills/{focus_area_key}` — Verified practice plan lookup
- `POST /api/v1/assistant/query` — Grounded rule-based companion
- `POST /api/v1/recovery/assess` — Non-diagnostic strain indicators & recovery guidance
- `POST /api/v1/evaluate/benchmark` — Reference coordinate MAE & video sample evaluation
