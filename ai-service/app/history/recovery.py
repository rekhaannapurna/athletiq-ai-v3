"""Non-diagnostic biomechanical strain indicators and recovery guidance engine."""

from typing import Dict, List, Any, Optional


RECOVERY_DISCLAIMER = (
    "Strain indicators and recovery suggestions are informational training-load and 2D movement proxies only. "
    "They are NOT a medical diagnosis, clinical assessment, or injury prediction. Consult a qualified sports physician "
    "or physiotherapist for pain, swelling, or suspected injury."
)


def assess_strain_and_recovery(
    latest_metrics: List[Dict[str, Any]],
    load_logs: List[Dict[str, Any]],
) -> Dict[str, Any]:
    """Compute interpretable strain indicators and recovery guidance from real metrics & load logs."""
    metric_map = {m.get("metric_name"): m for m in latest_metrics if m.get("metric_value") is not None and m.get("is_reliable")}

    indicators: List[Dict[str, Any]] = []
    guidance: List[Dict[str, Any]] = []
    elevated_flags = 0
    moderate_flags = 0

    # 1. Knee-angle oscillation strain proxy
    knee_var = metric_map.get("knee_angle_variation")
    if knee_var:
        val = float(knee_var["metric_value"])
        if val > 20.0:
            level = "ELEVATED"
            elevated_flags += 1
            detail = f"High front-knee angle variation ({val}° SD) can indicate increased lower-limb deceleration demand."
            guidance.append({
                "category": "MOBILITY_AND_CONTROL",
                "title": "Lower-Body Stability & Eccentric Warm-Up",
                "action": "Prioritize 10 min of hip-hinge, ankle dorsiflexion mobility, and slow-tempo lunge holds before batting.",
            })
        elif val > 14.0:
            level = "MODERATE"
            moderate_flags += 1
            detail = f"Moderate front-knee variation ({val}° SD) observed across batting frames."
        else:
            level = "LOW"
            detail = f"Steady front-knee control ({val}° SD) observed in reliable frames."
        indicators.append({
            "key": "knee_oscillation_strain",
            "label": "Lower-Limb Knee Stability Demand",
            "level": level,
            "measured_value": f"{val} degrees SD",
            "detail": detail,
        })
    else:
        indicators.append({
            "key": "knee_oscillation_strain",
            "label": "Lower-Limb Knee Stability Demand",
            "level": "INSUFFICIENT_DATA",
            "measured_value": "Unavailable",
            "detail": "Complete a reliable batting analysis to evaluate knee stability demand.",
        })

    # 2. Shoulder alignment asymmetry proxy
    sh_tilt = metric_map.get("shoulder_alignment_angle")
    if sh_tilt:
        val = float(sh_tilt["metric_value"])
        if val > 20.0:
            level = "ELEVATED"
            elevated_flags += 1
            detail = f"Pronounced shoulder tilt ({val}°) may increase lateral trunk strain during repeated drives."
            guidance.append({
                "category": "POSTURAL_RECOVERY",
                "title": "Thoracic Rotation & Shoulder Reset",
                "action": "Include thoracic open-book rotations and scapular wall slides during cool-down.",
            })
        elif val > 12.0:
            level = "MODERATE"
            moderate_flags += 1
            detail = f"Moderate shoulder alignment tilt ({val}°) recorded."
        else:
            level = "LOW"
            detail = f"Balanced shoulder alignment ({val}°) recorded."
        indicators.append({
            "key": "shoulder_asymmetry_strain",
            "label": "Upper-Trunk Alignment Demand",
            "level": level,
            "measured_value": f"{val} degrees",
            "detail": detail,
        })
    else:
        indicators.append({
            "key": "shoulder_asymmetry_strain",
            "label": "Upper-Trunk Alignment Demand",
            "level": "INSUFFICIENT_DATA",
            "measured_value": "Unavailable",
            "detail": "Complete a reliable batting analysis to evaluate shoulder alignment demand.",
        })

    # 3. 7-Day Workload, Soreness & Sleep Readiness
    total_minutes = sum(int(l.get("duration_minutes") or 0) for l in load_logs)
    rpes = [int(l["rpe_score"]) for l in load_logs if l.get("rpe_score") is not None]
    soreness_list = [int(l["soreness_level"]) for l in load_logs if l.get("soreness_level") is not None]
    sleeps = [float(l["sleep_hours"]) for l in load_logs if l.get("sleep_hours") is not None]

    avg_rpe = round(sum(rpes) / len(rpes), 2) if rpes else None
    avg_soreness = round(sum(soreness_list) / len(soreness_list), 2) if soreness_list else None
    avg_sleep = round(sum(sleeps) / len(sleeps), 2) if sleeps else None

    if load_logs:
        if total_minutes > 360 or (avg_soreness is not None and avg_soreness >= 4.0) or (avg_rpe is not None and avg_rpe >= 8.5):
            w_level = "ELEVATED"
            elevated_flags += 1
            w_detail = f"7-day workload is {total_minutes} min (avg RPE {avg_rpe or 'N/A'}, soreness {avg_soreness or 'N/A'}/5)."
            guidance.append({
                "category": "WORKLOAD_PACING",
                "title": "Schedule an Active Recovery / Low-Impact Session",
                "action": "Reduce high-intensity net volume by 30–40% for 24–48 hours; focus on shadow drills, hydration, and light mobility.",
            })
        elif total_minutes > 200 or (avg_soreness is not None and avg_soreness >= 3.0):
            w_level = "MODERATE"
            moderate_flags += 1
            w_detail = f"7-day workload is {total_minutes} min with moderate self-reported soreness ({avg_soreness or 'N/A'}/5)."
        else:
            w_level = "LOW"
            w_detail = f"7-day workload ({total_minutes} min) and soreness ({avg_soreness or 'N/A'}/5) appear well-paced."
    else:
        w_level = "INSUFFICIENT_DATA"
        w_detail = "No recent training load check-ins logged. Log session RPE, duration, soreness, and sleep to track recovery readiness."

    indicators.append({
        "key": "acute_workload_strain",
        "label": "7-Day Training Load & Soreness",
        "level": w_level,
        "measured_value": f"{total_minutes} min" if load_logs else "No logs",
        "detail": w_detail,
    })

    if avg_sleep is not None and avg_sleep < 7.0:
        moderate_flags += 1
        guidance.append({
            "category": "SLEEP_AND_RECOVERY",
            "title": "Prioritize Sleep Recovery Window",
            "action": f"Average logged sleep is {avg_sleep} hrs/night. Aim for 7.5–9 hours to support neuromuscular recovery between batting blocks.",
        })

    if not guidance:
        guidance.append({
            "category": "BASELINE_RECOVERY",
            "title": "Standard Post-Session Cool-Down",
            "action": "Maintain 8–10 minutes of calf, hamstring, hip-flexor, and forearm stretching plus hydration after nets.",
        })

    has_any_data = bool(metric_map) or bool(load_logs)
    if not has_any_data:
        overall = "INSUFFICIENT_DATA"
    elif elevated_flags >= 1:
        overall = "ELEVATED"
    elif moderate_flags >= 1:
        overall = "MODERATE"
    else:
        overall = "LOW"

    return {
        "overall_strain_level": overall,
        "acute_load_minutes_7d": total_minutes,
        "avg_rpe": avg_rpe,
        "avg_soreness": avg_soreness,
        "avg_sleep_hours": avg_sleep,
        "indicators": indicators,
        "recovery_guidance": guidance,
        "disclaimer": RECOVERY_DISCLAIMER,
    }
