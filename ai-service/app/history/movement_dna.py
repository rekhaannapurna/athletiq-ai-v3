"""ATHLETIQ Movement DNA — longitudinal movement signature aggregator."""

from typing import Dict, List, Any
from app.history.consistency import compute_series_consistency


DNA_DISCLAIMER = (
    "ATHLETIQ Movement DNA summarizes historical video-derived pose measurements across your completed sessions. "
    "Missing data is excluded (never treated as zero). This profile is not biometric/biological identification "
    "and is not a scientifically validated athletic identity."
)


def build_movement_dna(sessions: List[Dict[str, Any]]) -> Dict[str, Any]:
    """Aggregate completed session metrics into a Movement DNA signature."""
    tracked_keys = [
        "front_knee_angle",
        "knee_angle_variation",
        "head_position_variation",
        "shoulder_alignment_angle",
        "hip_rotation_indicator",
        "stride_consistency",
        "body_balance_indicator",
    ]

    metric_histories: Dict[str, List[Dict[str, Any]]] = {k: [] for k in tracked_keys}
    for sess in sessions:
        analysis_id = sess.get("analysis_id")
        recorded_at = sess.get("completed_at") or sess.get("created_at")
        for m in sess.get("metrics", []):
            name = m.get("metric_name")
            val = m.get("metric_value")
            if name in metric_histories and val is not None:
                metric_histories[name].append(
                    {
                        "analysis_id": analysis_id,
                        "recorded_at": recorded_at,
                        "value": float(val),
                        "confidence": m.get("confidence"),
                        "is_reliable": bool(m.get("is_reliable", False)),
                    }
                )

    signature: Dict[str, Any] = {}
    patterns: List[str] = []

    for key, entries in metric_histories.items():
        reliable_entries = [e for e in entries if e["is_reliable"]]
        vals = [e["value"] for e in reliable_entries]
        stats = compute_series_consistency(key, vals)
        confs = [e["confidence"] for e in entries if e["confidence"] is not None]
        avg_conf = round(sum(confs) / len(confs), 3) if confs else None

        trend_delta = None
        if len(vals) >= 2:
            trend_delta = round(vals[-1] - vals[0], 4)

        signature[key] = {
            "session_count_total": len(entries),
            "session_count_reliable": len(reliable_entries),
            "latest_value": vals[-1] if vals else None,
            "trend_delta_first_to_latest": trend_delta,
            "avg_reliability": avg_conf,
            "consistency": stats,
            "history": entries,
        }

        if len(vals) >= 2 and stats["cv_percent"] is not None:
            if stats["cv_percent"] <= 15.0:
                patterns.append(f"{key}: stable pattern across {len(vals)} reliable sessions (CV {stats['cv_percent']}%).")
            else:
                patterns.append(f"{key}: notable session-to-session variation across {len(vals)} reliable sessions (CV {stats['cv_percent']}%).")

    return {
        "completed_session_count": len(sessions),
        "signature": signature,
        "observed_patterns": patterns,
        "disclaimer": DNA_DISCLAIMER,
    }
