# ATHLETIQ AI — Your Personal AI Athletic Intelligence System (v2.0)

> *"Analyze Your Movement. Understand Your Game. Engineer Your Improvement."*

**Core Loop:** `RECORD → ANALYZE → UNDERSTAND → EXPERIMENT → PRACTICE → RE-MEASURE → VERIFY → GROW`

---

## 1. System Overview & Key Capabilities

ATHLETIQ AI extends the v1.0 video pose-analysis foundation into a continuous, evidence-linked athlete development platform:

- **Smart Camera Setup Assistant:** Evaluates video resolution, FPS, lighting luminance, sharpness/stability, athlete visibility, full-body framing, occlusion, and camera angle suitability before analysis.
- **AI Performance Replay:** Frame-by-frame navigation, slow-motion (`0.25x / 0.5x / 1x`), original vs annotated video toggle, synchronized skeleton overlay, clickable joint-angle inspection, and timestamped movement events.
- **Technique Confidence Map:** Interactive SVG body skeleton classifying landmark visibility into `HIGH`, `MEDIUM`, `LOW`, and `NOT_AVAILABLE`. Unreliable measurements are never displayed as confirmed results.
- **ATHLETIQ Movement DNA & Consistency Index:** Longitudinal movement signature across completed sessions with statistical Mean, Sample SD, Range, Coefficient of Variation, Sample Size, and explicit non-causal disclaimers. Missing data is never treated as zero.
- **AI Technique Change Lab:** 7-step experiment workflow linking a baseline analysis, focus area, structured practice drills, drill tracking, follow-up comparability validation, measurement delta calculation, and one of four strict outcomes (`MEASURABLE_CHANGE_OBSERVED`, `NO_MEANINGFUL_CHANGE_DETECTED`, `INCONCLUSIVE_INSUFFICIENT_DATA`, `VIDEOS_NOT_COMPARABLE`).
- **Practice Experiment Generator & Planner:** Verified drill library mapped to supported cricket batting observations with daily checklist, practice calendar, and completion logs.
- **Coach Verification Layer:** Assigned coaches independently verify AI observations (`CONFIRMED`, `NEEDS_CORRECTION`, `NOT_APPLICABLE`, `ADDITIONAL_OBSERVATION`) and submit contextual feedback.
- **Personal AI Training Companion:** Grounded Q&A assistant backed strictly by the authenticated athlete's stored records and configurable coaching rules, citing session IDs and rejecting medical/injury questions.
- **Athlete Growth Timeline & PDF Reports:** Chronological milestone explorer and downloadable OpenPDF analysis reports.
- **Biomechanical Strain & Recovery Guidance:** Non-diagnostic lower-limb/trunk strain proxies, 7-day workload/RPE/soreness/sleep check-ins, and pacing/recovery recommendations.
- **Admin Governance & AI Evaluation Module:** User/coach-assignment management, configurable evaluation rule thresholds, job retry logs, and reference coordinate MAE benchmarking.

---

## 2. Project Structure

```
AthletIQ/
├── ai-service/        # Python 3.11 + FastAPI + MediaPipe + OpenCV + NumPy (port 8001)
├── backend/           # Java Spring Boot 3.4 + Spring Security + JWT + JPA + Flyway + OpenPDF (port 8080)
├── frontend/          # React 18 + TypeScript + Vite + Tailwind CSS + Recharts (port 5173)
├── database/          # Standalone MySQL 8 initialization script (init.sql)
├── docs/              # Architecture, ER diagram, Requirement Mapping, API, Migration & Evaluation docs
└── .env.example       # Environment configuration template
```

See also:
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)
- [docs/REQUIREMENT_MAPPING.md](docs/REQUIREMENT_MAPPING.md)
- [docs/DATABASE_MIGRATION_PLAN.md](docs/DATABASE_MIGRATION_PLAN.md)
- [docs/API_DOCUMENTATION.md](docs/API_DOCUMENTATION.md)
- [docs/AI_EVALUATION_METHODOLOGY.md](docs/AI_EVALUATION_METHODOLOGY.md)

---

## 3. Prerequisites (Windows)

- **Java JDK 21+** (verified on JDK 26 targeting Java 21 bytecode)
- **Apache Maven 3.9+**
- **Python 3.11**
- **Node.js 20 LTS** & **npm**
- **MySQL Server 8.0**

---

## 4. Environment Configuration

Copy `.env.example` or export environment variables before starting the backend:

| Variable | Default | Description |
|---|---|---|
| `SERVER_PORT` | `8080` | Spring Boot HTTP port |
| `DB_URL` | `jdbc:mysql://localhost:3306/athletiq_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` | MySQL 8 JDBC URL |
| `DB_USERNAME` | `root` | MySQL username |
| `DB_PASSWORD` | `root` | MySQL password |
| `JWT_SECRET` | *(64+ char secret)* | HMAC-SHA512 signing key for JWTs |
| `AI_SERVICE_URL` | `http://127.0.0.1:8001` | Python FastAPI AI microservice URL |
| `VIDEO_STORAGE_DIR` | `./storage/videos` | Private directory for uploaded videos |
| `ANNOTATED_STORAGE_DIR` | `./storage/annotated` | Private directory for annotated MP4 outputs |

---

## 5. Setup & Startup Instructions (Windows PowerShell)

### Step 1: Initialize MySQL 8 Database
Ensure the MySQL 8.0 Windows service is running, then run:
```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p < database\init.sql
```
*(Flyway automatically applies `V1__v1_core_schema.sql`, `V2__v2_innovation_schema.sql`, and `V3__seed_data.sql` on Spring Boot startup.)*

### Step 2: Setup & Start Python AI Service (Port 8001)
```powershell
cd ai-service
python -m venv .venv
.\.venv\Scripts\pip.exe install -r requirements.txt
.\.venv\Scripts\uvicorn.exe app.main:app --host 0.0.0.0 --port 8001
```

### Step 3: Start Java Spring Boot Backend (Port 8080)
```powershell
cd backend
$env:JAVA_HOME = "C:\Program Files\Java\jdk-26.0.1"
$env:DB_PASSWORD = "your_mysql_password"
mvn.cmd spring-boot:run
```

### Step 4: Setup & Start React Frontend (Port 5173)
```powershell
cd frontend
npm install
npm run dev
```
Open `http://localhost:5173` in Chrome/Edge/Firefox.

### Demo Accounts (Seeded Automatically)
| Role | Email | Password |
|---|---|---|
| Athlete | `athlete@athletiq.ai` | `Athlete@123` |
| Coach | `coach@athletiq.ai` | `Coach@123` |
| Admin | `admin@athletiq.ai` | `Admin@123` |

---

## 6. Testing Instructions

- **Python AI Unit, Pipeline & Benchmark Tests:**
  ```powershell
  cd ai-service
  .\.venv\Scripts\pytest.exe -v
  ```
- **Spring Boot Integration, Security, RBAC & v2.0 Workflow Tests (H2 MySQL-mode + Flyway):**
  ```powershell
  cd backend
  $env:JAVA_HOME = "C:\Program Files\Java\jdk-26.0.1"
  mvn.cmd test
  ```
- **Frontend TypeScript & Production Build Check:**
  ```powershell
  cd frontend
  npm run build
  ```

---

## 7. Troubleshooting Guide

- **MySQL Access Denied / Connection Refused:** Confirm MySQL80 Windows service is running (`services.msc`) and verify `DB_USERNAME` / `DB_PASSWORD`.
- **MediaPipe / OpenCV Video Codec Issues:** Ensure uploaded files are valid H.264/MP4 or MOV videos; corrupted or 0-byte videos are rejected cleanly with `400 Bad Request`.
- **AI Service Offline:** If port `8001` is not running, video uploads remain saved (`PRECHECK_UNAVAILABLE`), analysis jobs record a failed-task log in `analysis_job_logs`, and the AI Companion falls back to stored SQL session summaries.
- **Java Path Conflicts on Windows:** Set `$env:JAVA_HOME` explicitly to your JDK 21+ installation directory before running `mvn.cmd`.
