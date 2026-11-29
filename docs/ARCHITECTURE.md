# ATHLETIQ AI v2.0 — System Architecture & Scientific Design

**Product:** ATHLETIQ AI – Your Personal AI Athletic Intelligence System  
**Tagline:** *"Analyze Your Movement. Understand Your Game. Engineer Your Improvement."*  
**Core Cycle:** `RECORD → ANALYZE → UNDERSTAND → EXPERIMENT → PRACTICE → RE-MEASURE → VERIFY → GROW`

---

## 1. Architectural Overview

ATHLETIQ AI preserves the v1.0 3-tier Client-Server + AI Microservice architecture while extending every layer for longitudinal athlete profiling, practice experimentation, video comparability, confidence mapping, coach verification, and grounded AI assistance.

```mermaid
flowchart LR
    subgraph Client["Frontend Layer (React 18 + TypeScript + Tailwind + Recharts)"]
        UI_PUB["Landing / Auth / Consent"]
        UI_ATH["Athlete Workspace\n(Replay, Confidence Map, DNA, Change Lab, Companion, Planner, Timeline)"]
        UI_COA["Coach Workspace\n(My Athletes, Verification, DNA, Experiments, Feedback)"]
        UI_ADM["Admin Workspace\n(Users, Assignments, Rules, AI Jobs, Monitoring)"]
    end

    subgraph Backend["Application Layer (Java Spring Boot 3 + Spring Security + JWT + JPA + Flyway)"]
        AUTH["Auth & RBAC Guard\n(Ownership + Coach Assignment)"]
        CORE["Core Services\n(Video, Async Analysis Queue + Retry, PDF Reports, Notifications)"]
        V2["v2.0 Intelligence Services\n(Movement DNA, Consistency, Change Lab, Practice, Verification, Timeline, Companion)"]
    end

    subgraph AI["AI Processing Layer (Python 3.11 + FastAPI + MediaPipe + OpenCV + NumPy)"]
        VIS["vision/\nvideo_reader, camera_quality, pose_detector, video_annotator"]
        MEAS["measurement/\ngeometry, confidence, biomechanics"]
        RULE["rules/\ncricket_batting (configurable thresholds)"]
        REC["recommendations/\ndrill_engine (validated mappings)"]
        HIST["history/\nconsistency, movement_dna, change_lab"]
        EVAL["evaluation/\nbenchmark & MAE validator"]
        ASST["assistant/\ngrounded rule-based / optional LLM companion"]
    end

    subgraph Data["Data & Storage Layer"]
        DB[("MySQL 8\n(v1.0 Core + 11 v2.0 Tables)")]
        FS[("Private Video Storage\n(Original + Annotated MP4)")]
    end

    Client <-->|"HTTPS / REST + JWT"| Backend
    Backend <-->|"HTTP / JSON + Local Protected File Ref"| AI
    Backend <-->|"Spring Data JPA / Flyway"| DB
    Backend <--> FS
    AI -->|"Reads/Writes Protected Video"| FS
```

---

## 2. Technology Stack (Preserved & Extended)

| Layer | Technologies | Notes |
|---|---|---|
| **Frontend** | React 18, TypeScript, Vite, Tailwind CSS, Recharts, Lucide Icons | Role-aware navigation, interactive SVG Confidence Map, frame-by-frame synced Video Replay |
| **Backend** | Java (compiled to JDK 21 bytecode), Spring Boot 3.4, Spring Security, JJWT 0.12, Spring Data JPA, Flyway, OpenPDF | Non-blocking `@Async` job queue, retry + deduplication, strict RBAC & ownership guards |
| **AI Service** | Python 3.11, FastAPI, MediaPipe Pose, OpenCV, NumPy, Pydantic | Strictly separated sub-packages (`vision`, `measurement`, `rules`, `recommendations`, `history`, `evaluation`, `assistant`) |
| **Database** | MySQL 8.0 | Normalized relational schema with foreign keys, indexes, and immutable evaluation snapshots |

---

## 3. Database Entity-Relationship Diagram

```mermaid
erDiagram
    users ||--o| athlete_profiles : has
    users ||--o| coach_profiles : has
    users ||--o{ notifications : receives
    users ||--o{ ai_assistant_conversations : asks
    sports ||--o{ activities : defines
    athlete_profiles ||--o{ videos : uploads
    videos ||--o{ analyses : triggers
    activities ||--o{ analyses : classifies
    analyses ||--o{ pose_measurements : stores
    analyses ||--o{ performance_metrics : measures
    analyses ||--o{ recommendations : generates
    analyses ||--o{ movement_events : detects
    analyses ||--o{ coach_feedback : receives
    analyses ||--o{ coach_verifications : verified_by
    coach_profiles ||--o{ coach_assignments : assigned
    athlete_profiles ||--o{ coach_assignments : paired
    athlete_profiles ||--o| athlete_movement_profiles : maintains
    athlete_profiles ||--o{ movement_baselines : snapshots
    athlete_profiles ||--o{ practice_experiments : runs
    experiment_focus_areas ||--o{ practice_experiments : targets
    experiment_focus_areas ||--o{ practice_drills : maps_to
    practice_experiments ||--o{ athlete_drill_progress : tracks
    practice_drills ||--o{ athlete_drill_progress : logged_in
    practice_experiments ||--o| experiment_results : concludes
    athlete_profiles ||--o{ athlete_milestones : achieves
```

---

## 4. Scientific Validation & Mathematical Formulas

All raw measurements are strictly separated from biomechanical interpretations and coaching recommendations.

### 4.1 2D/Normalized Joint Angle Calculation
Given three detected landmarks $A = (x_A, y_A)$, $B = (x_B, y_B)$ (vertex), and $C = (x_C, y_C)$:
$$\vec{u} = A - B, \quad \vec{v} = C - B$$
$$\cos(\theta) = \operatorname{clamp}\left(\frac{\vec{u} \cdot \vec{v}}{\|\vec{u}\|\|\vec{v}\|}, -1.0, 1.0\right)$$
$$\theta = \arccos(\cos(\theta)) \times \frac{180}{\pi} \quad (\text{degrees} \in [0^\circ, 180^\circ])$$
- **Guard:** If $\|\vec{u}\| < 10^{-6}$ or $\|\vec{v}\| < 10^{-6}$, or any landmark has visibility $< 0.50$, the angle is flagged **UNRELIABLE / NOT_AVAILABLE** and excluded from confirmed statistics.

### 4.2 Movement Measurements (Cricket Batting Proxies)
All spatial distances are normalized by the athlete's detected torso height $H_{\text{torso}} = \|\text{MidShoulder} - \text{MidHip}\|$ in each frame so normalized 2D coordinates are never misinterpreted as physical meters/centimeters:

| Metric Key | Mathematical Definition | Unit | Source / Rule Basis |
|---|---|---|---|
| `front_knee_angle` | Angle at `left_knee` (`left_hip`–`left_knee`–`left_ankle`) or right-side equivalent for left-handed stance | `degrees` | Configurable cricket batting stance/stride proxy |
| `knee_angle_variation` | Sample standard deviation $\sigma$ of valid `front_knee_angle` across active frames | `degrees` | Movement stability proxy (Cricket Coaching Reference Rules) |
| `head_position_variation` | $\sigma\left(\frac{x_{\text{nose}} - x_{\text{mid\_hip}}}{H_{\text{torso}}}\right)$ across valid frames | `torso_ratio` | Head-stillness proxy during batting setup/execution |
| `shoulder_alignment_angle` | $|\arctan2(y_{\text{R\_shoulder}} - y_{\text{L\_shoulder}}, x_{\text{R\_shoulder}} - x_{\text{L\_shoulder}})|$ wrapped to $[0^\circ, 90^\circ]$ | `degrees` | Shoulder levelness proxy in image plane |
| `hip_rotation_indicator` | Range ($\max - \min$) of normalized hip width $\frac{|x_{\text{R\_hip}} - x_{\text{L\_hip}}|}{H_{\text{torso}}}$ across frames | `torso_ratio` | 2D projection proxy for pelvic rotation |
| `stride_consistency` | Normalized ankle separation $\frac{|x_{\text{L\_ankle}} - x_{\text{R\_ankle}}|}{H_{\text{torso}}}$ SD/mean across stride frames | `torso_ratio` | Front-foot stride repeatability proxy |
| `body_balance_indicator` | Horizontal offset of `nose` relative to midpoint of `left_ankle` & `right_ankle`, normalized by $H_{\text{torso}}$ | `torso_ratio` | Center-of-mass projection proxy (2D) |
| `movement_timing_duration` | Time span from initiation event (first significant wrist/knee velocity peak) to peak follow-through | `seconds` | Temporal cadence proxy from frame timestamps |

### 4.3 ATHLETIQ Consistency Index (Documented & Interpretable)
For any comparable metric series $\{m_1, m_2, \dots, m_n\}$ ($n \ge 2$ valid frames or sessions):
- **Mean:** $\bar{m} = \frac{1}{n}\sum_{i=1}^n m_i$
- **Sample Standard Deviation:** $s = \sqrt{\frac{1}{n-1}\sum_{i=1}^n (m_i - \bar{m})^2}$
- **Range:** $R = \max(m) - \min(m)$
- **Coefficient of Variation:** $CV = \frac{s}{|\bar{m}|} \times 100\%$ (computed only when $|\bar{m}| > 10^{-3}$; otherwise marked N/A)
- **Normalized Consistency Score (0–100, secondary summary):** $\text{CI} = \operatorname{clamp}(100 \times (1 - \min(CV / 100, 1)), 0, 100)$, **always displayed alongside raw Mean, SD, Range, CV, and Sample Size $n$**, with explicit disclaimer: *"Consistency measures repeatability across attempts/sessions; it does NOT equal biomechanical correctness."*

### 4.4 Technique Confidence Classification
| Class | Visibility Score ($v$) Threshold | UI & Metric Policy |
|---|---|---|
| `HIGH` | $v \ge 0.75$ | Clearly visible; included in confirmed metrics and Movement DNA |
| `MEDIUM` | $0.50 \le v < 0.75$ | Partially uncertain; included with caution indicator |
| `LOW` | $0.20 \le v < 0.50$ | Unreliable detection; **never displayed as a confirmed measurement** |
| `NOT_AVAILABLE` | $v < 0.20$ or landmark missing | Undetectable; **never interpreted as zero** |

### 4.5 Measurement Limitations (Always Disclosed)
1. Single-camera 2D pose estimation cannot directly measure true 3D joint torques, bat speed in km/h, or physical distance in meters.
2. Perspective foreshortening depends on camera elevation and azimuth angle relative to the batter.
3. Clothing, bat/pad occlusion, motion blur, or poor lighting degrade landmark visibility.
4. Threshold rules are configurable coaching heuristics for educational review — **not medically validated or professional diagnostic standards**.
