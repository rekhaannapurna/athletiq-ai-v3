"""ATHLETIQ Consistency Index — interpretable statistical movement-repeatability calculations."""

import math
from typing import Dict, List, Optional, Any
import numpy as np


CONSISTENCY_DISCLAIMER = (
    "Consistency measures repeatability across comparable frames or sessions (Mean, SD, Range, CV). "
    "High consistency does NOT equal biomechanically correct technique."
)
CONSISTENCY_FORMULA = "CI = clamp(100 * (1 - min(CV / 100, 1)), 0, 100), where CV = (SD / |Mean|) * 100"


def compute_series_consistency(metric_name: str, values: List[float]) -> Dict[str, Any]:
    """Compute Mean, Sample SD, Range, CV, Sample Size, and documented CI."""
    clean = [float(v) for v in values if v is not None and not math.isnan(v)]
    n = len(clean)
    if n < 2:
        return {
            "metric_name": metric_name,
            "sample_size": n,
            "mean": round(clean[0], 4) if n == 1 else None,
            "std_dev": None,
            "range": None,
            "cv_percent": None,
            "consistency_score": None,
            "status": "INSUFFICIENT_DATA",
            "formula": CONSISTENCY_FORMULA,
            "disclaimer": CONSISTENCY_DISCLAIMER,
        }

    arr = np.array(clean, dtype=np.float64)
    mean_val = float(np.mean(arr))
    sd_val = float(np.std(arr, ddof=1))
    rng_val = float(np.max(arr) - np.min(arr))

    cv_pct: Optional[float] = None
    ci_score: Optional[float] = None
    if abs(mean_val) > 1e-3:
        cv_pct = round((sd_val / abs(mean_val)) * 100.0, 2)
        ci_score = round(max(0.0, min(100.0, 100.0 * (1.0 - min(cv_pct / 100.0, 1.0)))), 2)

    return {
        "metric_name": metric_name,
        "sample_size": n,
        "mean": round(mean_val, 4),
        "std_dev": round(sd_val, 4),
        "range": round(rng_val, 4),
        "cv_percent": cv_pct,
        "consistency_score": ci_score,
        "status": "COMPUTED",
        "formula": CONSISTENCY_FORMULA,
        "disclaimer": CONSISTENCY_DISCLAIMER,
    }


def compute_multi_metric_consistency(series_map: Dict[str, List[float]]) -> Dict[str, Any]:
    per_metric = {name: compute_series_consistency(name, vals) for name, vals in series_map.items()}
    valid_scores = [m["consistency_score"] for m in per_metric.values() if m["consistency_score"] is not None]
    overall = round(float(np.mean(valid_scores)), 2) if valid_scores else None
    return {
        "overall_consistency_score": overall,
        "metrics": per_metric,
        "formula": CONSISTENCY_FORMULA,
        "disclaimer": CONSISTENCY_DISCLAIMER,
    }
