"""Personal AI Training Companion — grounded, athlete-scoped assistant with rule-based fallback."""

from typing import Dict, List, Any


SAFETY_DISCLAIMER = (
    "Guidance is grounded strictly in your stored ATHLETIQ AI analysis records and configurable coaching rules. "
    "This assistant does not provide medical diagnosis, injury prediction, or guaranteed professional outcomes."
)


def answer_athlete_question(
    athlete_name: str,
    question: str,
    analyses: List[Dict[str, Any]],
    movement_dna: Dict[str, Any] | None,
    active_experiments: List[Dict[str, Any]],
    verified_rules: Dict[str, Any],
    drill_library: List[Dict[str, Any]],
) -> Dict[str, Any]:
    """Answer using strictly provided athlete records; never fabricates scores or gives medical advice."""
    q = question.lower().strip()
    citations: List[Dict[str, Any]] = []
    uncertainties: List[str] = []

    # Guardrail against medical or injury questions
    medical_terms = ("injury", "pain", "torn", "ligament", "doctor", "diagnos", "physio", "rehab", "fracture", "sprain")
    if any(t in q for t in medical_terms):
        return {
            "answer": (
                "I cannot provide medical advice, injury risk predictions, or clinical diagnoses. "
                "Please consult a qualified sports physician or physiotherapist for pain or injury concerns. "
                "I can only review your recorded movement measurements and practice drills."
            ),
            "citations": [],
            "uncertainties": ["Medical and injury topics are outside the scope of ATHLETIQ AI."],
            "mode": "RULE_BASED_GUARDRAIL",
            "disclaimer": SAFETY_DISCLAIMER,
        }

    completed = [a for a in analyses if a.get("status") == "COMPLETED"]
    if not completed:
        return {
            "answer": (
                f"Hi {athlete_name}, you do not have any completed analysis sessions stored yet, so I cannot cite movement measurements. "
                "Upload a cricket batting video on the New Analysis page and run the Smart Camera Setup check first."
            ),
            "citations": [],
            "uncertainties": ["No completed analysis sessions are currently available in your record."],
            "mode": "RULE_BASED_GROUNDED",
            "disclaimer": SAFETY_DISCLAIMER,
        }

    latest = completed[0]
    latest_id = latest.get("analysis_id")
    latest_metrics = {m["metric_name"]: m for m in latest.get("metrics", []) if m.get("metric_value") is not None}

    # 1. Latest practice experiment query
    if "experiment" in q or "change lab" in q or "measurable change" in q:
        if not active_experiments:
            answer = "You do not have any recorded Technique Change Lab experiments yet. Start one from the Technique Change Lab page using a completed baseline analysis."
            uncertainties.append("No practice experiments exist in your database records.")
        else:
            exp = active_experiments[0]
            res = exp.get("result")
            citations.append({"type": "experiment", "experiment_id": exp.get("experiment_id"), "focus_area": exp.get("focus_area_key")})
            if res:
                answer = (
                    f"Your latest practice experiment (Experiment #{exp.get('experiment_id')} focusing on {exp.get('focus_area_key')}) "
                    f"recorded outcome: {res.get('outcome')}. Baseline {res.get('target_metric_name')}: {res.get('baseline_value')}, "
                    f"Follow-up: {res.get('followup_value')} (delta {res.get('absolute_difference')}). {res.get('summary')}"
                )
            else:
                answer = (
                    f"Experiment #{exp.get('experiment_id')} ({exp.get('focus_area_key')}) is currently '{exp.get('status')}' "
                    "and does not have a follow-up measurement comparison yet."
                )
                uncertainties.append("Follow-up video analysis has not been linked to this experiment yet.")
        return {"answer": answer, "citations": citations, "uncertainties": uncertainties, "mode": "RULE_BASED_GROUNDED", "disclaimer": SAFETY_DISCLAIMER}

    # 2. Drill suggestions
    if "drill" in q or "practice" in q or "suggest" in q:
        focus = active_experiments[0].get("focus_area_key") if active_experiments else None
        if not focus:
            obs_focus = [o.get("focus_area_key") for o in latest.get("observations", []) if o.get("category") == "FOCUS_OPPORTUNITY" and o.get("focus_area_key")]
            focus = obs_focus[0] if obs_focus else "head_position_stability"
        matched_drills = [d for d in drill_library if d.get("focus_area_key") == focus]
        citations.append({"type": "analysis", "analysis_id": latest_id})
        if matched_drills:
            lines = [f"- {d['name']}: {d['sets']} sets x {d['repetitions']} reps ({d['duration_minutes']} min) — {d['completion_criteria']}" for d in matched_drills]
            answer = f"Based on Session #{latest_id} and focus area '{focus}', here are your verified drills:\n" + "\n".join(lines)
        else:
            answer = f"Focus area '{focus}' was identified from Session #{latest_id}, but no matching verified drills were loaded."
            uncertainties.append("Verified drill list for the focus area was empty.")
        return {"answer": answer, "citations": citations, "uncertainties": uncertainties, "mode": "RULE_BASED_GROUNDED", "disclaimer": SAFETY_DISCLAIMER}

    # 3. Last three sessions / previous vs current
    if "last three" in q or "previous" in q or "changed" in q or "compare" in q:
        recent = completed[:3]
        if len(recent) < 2:
            citations.append({"type": "analysis", "analysis_id": latest_id})
            return {
                "answer": f"Only 1 completed session (#{latest_id}) is available right now, so multi-session changes cannot be calculated yet.",
                "citations": citations,
                "uncertainties": ["At least 2 completed sessions are required to compare historical changes."],
                "mode": "RULE_BASED_GROUNDED",
                "disclaimer": SAFETY_DISCLAIMER,
            }
        prev = recent[1]
        prev_metrics = {m["metric_name"]: m for m in prev.get("metrics", []) if m.get("metric_value") is not None}
        diffs = []
        for k, cur_m in latest_metrics.items():
            if k in prev_metrics:
                delta = round(cur_m["metric_value"] - prev_metrics[k]["metric_value"], 3)
                diffs.append(f"{k}: {prev_metrics[k]['metric_value']} -> {cur_m['metric_value']} {cur_m['unit']} (delta {delta:+})")
        for r in recent:
            citations.append({"type": "analysis", "analysis_id": r.get("analysis_id")})
        answer = (
            f"Comparing your latest {len(recent)} completed sessions (most recent #{latest_id} vs prior #{prev.get('analysis_id')}):\n"
            + ("\n".join(f"- {d}" for d in diffs) if diffs else "No overlapping reliable metrics between sessions.")
        )
        return {"answer": answer, "citations": citations, "uncertainties": uncertainties, "mode": "RULE_BASED_GROUNDED", "disclaimer": SAFETY_DISCLAIMER}

    # 4. Specific metric inquiry (knee, head, shoulder, stride, balance, focus)
    for keyword, metric_key in [
        ("knee", "knee_angle_variation"),
        ("head", "head_position_variation"),
        ("shoulder", "shoulder_alignment_angle"),
        ("stride", "stride_consistency"),
        ("balance", "body_balance_indicator"),
    ]:
        if keyword in q:
            m = latest_metrics.get(metric_key)
            citations.append({"type": "analysis", "analysis_id": latest_id, "metric_name": metric_key})
            if not m:
                uncertainties.append(f"{metric_key} was unavailable or had low landmark visibility in Session #{latest_id}.")
                answer = f"In Session #{latest_id}, {metric_key} could not be reliably measured due to insufficient landmark visibility."
            else:
                rule = verified_rules.get(metric_key, {})
                band = f"{rule.get('target_min')}–{rule.get('target_max')} {m['unit']}" if rule else "configured reference band"
                obs = next((o for o in latest.get("observations", []) if o.get("metric_name") == metric_key), None)
                obs_txt = obs["observed_result"] if obs else ""
                answer = (
                    f"In Session #{latest_id}, your {m['metric_label']} measured {m['metric_value']} {m['unit']} "
                    f"(confidence {round((m.get('confidence') or 0) * 100)}%, sample size {m.get('sample_size')}). "
                    f"Reference band: {band}. {obs_txt}"
                )
            return {"answer": answer, "citations": citations, "uncertainties": uncertainties, "mode": "RULE_BASED_GROUNDED", "disclaimer": SAFETY_DISCLAIMER}

    # 5. Default summary / "Which measurement should I focus on?"
    focus_obs = [o for o in latest.get("observations", []) if o.get("category") == "FOCUS_OPPORTUNITY"]
    citations.append({"type": "analysis", "analysis_id": latest_id})
    if focus_obs:
        top = focus_obs[0]
        citations.append({"type": "metric", "metric_name": top.get("metric_name"), "analysis_id": latest_id})
        answer = (
            f"Based on your latest completed session (Session #{latest_id}), the primary measurement outside its configurable reference band is "
            f"{top.get('metric_name')}: {top.get('observed_result')} Suggested next step: {top.get('recommendation_text')}"
        )
    else:
        reliable_names = [f"{m['metric_label']} ({m['metric_value']} {m['unit']})" for m in latest_metrics.values() if m.get("is_reliable")]
        answer = (
            f"In Session #{latest_id}, your reliable measurements were within configurable reference bands: "
            + (", ".join(reliable_names[:4]) if reliable_names else "no confirmed metrics available.")
        )
    return {"answer": answer, "citations": citations, "uncertainties": uncertainties, "mode": "RULE_BASED_GROUNDED", "disclaimer": SAFETY_DISCLAIMER}
