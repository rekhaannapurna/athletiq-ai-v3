"""AI Technique Change Lab — comparability validation and non-causal measurement comparison."""

from typing import Dict, List, Any


def check_video_comparability(
    baseline_meta: Dict[str, Any],
    followup_meta: Dict[str, Any],
    baseline_metric: Dict[str, Any],
    followup_metric: Dict[str, Any],
) -> Dict[str, Any]:
    """Validate whether baseline and follow-up recordings are sufficiently comparable."""
    issues: List[str] = []
    quality_diffs: List[str] = []

    b_orient = baseline_meta.get("orientation")
    f_orient = followup_meta.get("orientation")
    if b_orient and f_orient and b_orient != f_orient:
        issues.append(f"Video orientation changed ({b_orient} vs {f_orient}).")

    b_angle = baseline_meta.get("camera_angle")
    f_angle = followup_meta.get("camera_angle")
    if b_angle and f_angle and b_angle != "UNCERTAIN" and f_angle != "UNCERTAIN" and b_angle != f_angle:
        issues.append(f"Camera angle differs significantly ({b_angle} vs {f_angle}), distorting 2D joint projections.")

    b_fps = float(baseline_meta.get("fps") or 0)
    f_fps = float(followup_meta.get("fps") or 0)
    if b_fps > 0 and f_fps > 0:
        ratio = max(b_fps, f_fps) / min(b_fps, f_fps)
        if ratio > 2.0:
            quality_diffs.append(f"Frame rate difference is large ({b_fps:.1f} fps vs {f_fps:.1f} fps).")

    b_w = int(baseline_meta.get("width") or 0)
    f_w = int(followup_meta.get("width") or 0)
    if b_w > 0 and f_w > 0:
        res_ratio = max(b_w, f_w) / min(b_w, f_w)
        if res_ratio > 2.2:
            quality_diffs.append(f"Resolution differs substantially ({b_w}px vs {f_w}px width).")

    b_rel = bool(baseline_metric.get("is_reliable", False))
    f_rel = bool(followup_metric.get("is_reliable", False))
    insufficient = (not b_rel) or (not f_rel) or (baseline_metric.get("metric_value") is None) or (followup_metric.get("metric_value") is None)

    return {
        "is_comparable": len(issues) == 0,
        "has_sufficient_data": not insufficient,
        "comparability_issues": issues,
        "recording_quality_differences": quality_diffs,
    }


def compare_experiment_sessions(
    baseline_meta: Dict[str, Any],
    followup_meta: Dict[str, Any],
    baseline_metrics: Dict[str, Dict[str, Any]],
    followup_metrics: Dict[str, Dict[str, Any]],
    target_metric_name: str,
) -> Dict[str, Any]:
    """Compare baseline and follow-up sessions and emit one of 4 strict experiment outcomes."""
    b_target = baseline_metrics.get(target_metric_name, {})
    f_target = followup_metrics.get(target_metric_name, {})

    comp = check_video_comparability(baseline_meta, followup_meta, b_target, f_target)

    b_val = b_target.get("metric_value")
    f_val = f_target.get("metric_value")
    b_conf = b_target.get("confidence")
    f_conf = f_target.get("confidence")

    abs_diff = None
    pct_diff = None
    if b_val is not None and f_val is not None:
        abs_diff = round(float(f_val) - float(b_val), 4)
        # Percentage difference is only mathematically meaningful if baseline is non-trivial
        if abs(float(b_val)) >= 0.05:
            pct_diff = round((abs_diff / abs(float(b_val))) * 100.0, 2)

    if not comp["is_comparable"]:
        outcome = "VIDEOS_NOT_COMPARABLE"
        summary = (
            "Videos are not sufficiently comparable: "
            + " ".join(comp["comparability_issues"])
            + " Re-record follow-up matching the baseline camera orientation and angle."
        )
    elif not comp["has_sufficient_data"]:
        outcome = "INCONCLUSIVE_INSUFFICIENT_DATA"
        summary = (
            "Inconclusive because of insufficient data: one or both sessions lacked reliable landmark visibility "
            f"for {target_metric_name}."
        )
    else:
        # Meaningful change threshold: >= 8% relative change or >= 3.0 deg for angle metrics
        unit = b_target.get("unit", "")
        if unit == "degrees":
            meaningful = abs(abs_diff or 0.0) >= 3.0
        else:
            meaningful = abs(abs_diff or 0.0) >= 0.03 or (pct_diff is not None and abs(pct_diff) >= 10.0)

        if meaningful:
            outcome = "MEASURABLE_CHANGE_OBSERVED"
            summary = (
                f"Measurable change observed in {target_metric_name}: moved from {b_val} to {f_val} {unit} "
                f"(delta {abs_diff:+}). Note: This indicates an observed measurement shift between recordings, "
                "not scientific proof of causation by the practice plan alone."
            )
        else:
            outcome = "NO_MEANINGFUL_CHANGE_DETECTED"
            summary = (
                f"No meaningful change detected in {target_metric_name}: {b_val} vs {f_val} {unit} "
                f"(delta {abs_diff:+} is within expected frame/pose measurement noise)."
            )

    # Secondary comparisons across all common reliable metrics
    all_deltas = []
    for k in sorted(set(baseline_metrics.keys()) & set(followup_metrics.keys())):
        bm = baseline_metrics[k]
        fm = followup_metrics[k]
        bv, fv = bm.get("metric_value"), fm.get("metric_value")
        d = round(float(fv) - float(bv), 4) if (bv is not None and fv is not None) else None
        p = round((d / abs(float(bv))) * 100.0, 2) if (d is not None and abs(float(bv)) >= 0.05) else None
        all_deltas.append(
            {
                "metric_name": k,
                "unit": bm.get("unit") or fm.get("unit"),
                "baseline_value": bv,
                "followup_value": fv,
                "absolute_difference": d,
                "percentage_difference": p,
                "baseline_confidence": bm.get("confidence"),
                "followup_confidence": fm.get("confidence"),
                "both_reliable": bool(bm.get("is_reliable") and fm.get("is_reliable")),
            }
        )

    return {
        "outcome": outcome,
        "target_metric_name": target_metric_name,
        "baseline_value": b_val,
        "followup_value": f_val,
        "absolute_difference": abs_diff,
        "percentage_difference": pct_diff,
        "baseline_confidence": b_conf,
        "followup_confidence": f_conf,
        "comparability": comp,
        "metric_comparisons": all_deltas,
        "summary": summary,
    }
