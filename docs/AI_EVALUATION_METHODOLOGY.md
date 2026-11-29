# ATHLETIQ AI v2.0 — AI Accuracy Evaluation Methodology

## 1. Evaluation Principles (§20.C)
- **Zero fabricated metrics:** ATHLETIQ AI never hardcodes or invents accuracy percentages.
- **Separation of geometric verification from pose-model quality:**
  1. **Geometric Joint-Angle Accuracy (MAE):** Tested against manually labelled coordinate triplets with exact analytical ground truth in `ai-service/app/evaluation/reference_dataset.json`.
  2. **Runtime Video Evaluation:** Measured directly on submitted test videos using MediaPipe Pose + OpenCV.

## 2. Measured Indicators
| Indicator | Calculation | Where Recorded |
|---|---|---|
| **Joint-Angle MAE** | $\frac{1}{N}\sum_{i=1}^{N} |\hat{\theta}_i - \theta_i^{\text{ref}}|$ in degrees across reference cases (`90°`, `180°`, `135°`, `45°`, `60°`) | `ai_evaluation_runs.joint_angle_mae_deg` |
| **Landmark Detection Availability** | Fraction of `(frames × 13 landmarks)` classified as `HIGH` or `MEDIUM` (`visibility >= 0.50`) | `evaluation/benchmark.py` & `confidence_map` |
| **Mean Landmark Visibility** | Mean of MediaPipe per-landmark visibility scores across evaluated frames | `evaluation/benchmark.py` |
| **Processing Success & Failure Rate** | `successes / total_videos` and `(total - successes) / total` | `ai_evaluation_runs` & `analysis_job_logs` |
| **Processing Time** | Wall-clock milliseconds (`time.perf_counter()`) per video | `analyses.processing_time_ms` |

## 3. Running the Benchmark
- Via Python: `POST http://localhost:8001/api/v1/evaluate/benchmark` with optional `{"video_paths": ["..."]}`.
- Via Admin Dashboard: **System Monitoring → Run Reference MAE Benchmark** (`POST /api/admin/evaluation/run`), persisting results to `ai_evaluation_runs`.
