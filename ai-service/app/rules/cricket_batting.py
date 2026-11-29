"""Cricket batting rule evaluation engine with configurable thresholds and documented sources."""

from copy import deepcopy
from typing import Dict, List, Optional, Any

from app.config import DEFAULT_CRICKET_BATTING_RULES
from app.rules.base import SportActivityEvaluator
from app.schemas.models import MetricResult, ObservationResult


class CricketBattingEvaluator(SportActivityEvaluator):
    sport_name = "Cricket"
    activity_name = "Cricket Batting"
    is_implemented = True

    def get_active_rules(
        self, custom_thresholds: Optional[Dict[str, Dict[str, float]]] = None
    ) -> Dict[str, Dict[str, Any]]:
        rules = deepcopy(DEFAULT_CRICKET_BATTING_RULES)
        if custom_thresholds:
            for key, overrides in custom_thresholds.items():
                if key in rules:
                    if "target_min" in overrides and overrides["target_min"] is not None:
                        rules[key]["target_min"] = float(overrides["target_min"])
                    if "target_max" in overrides and overrides["target_max"] is not None:
                        rules[key]["target_max"] = float(overrides["target_max"])
        return rules

    def evaluate(
        self,
        metrics: List[MetricResult],
        custom_thresholds: Optional[Dict[str, Dict[str, float]]] = None,
    ) -> List[ObservationResult]:
        rules = self.get_active_rules(custom_thresholds)
        metric_map = {m.metric_name: m for m in metrics}
        observations: List[ObservationResult] = []

        for metric_key, rule in rules.items():
            metric = metric_map.get(metric_key)
            if metric is None or metric.metric_value is None or not metric.is_reliable:
                observations.append(
                    ObservationResult(
                        observation_key=f"{metric_key}_insufficient_data",
                        metric_name=metric_key,
                        observed_result="Measurement unavailable or landmark visibility too low for a confirmed observation.",
                        rule_reference=f"{rule['rule_id']}: {rule['source']}",
                        recommendation_text="Re-record with clearer full-body framing and lighting before acting on this metric.",
                        category="DATA_RELIABILITY",
                        confidence=metric.confidence if metric else None,
                        is_confirmed=False,
                        focus_area_key=rule.get("focus_area_key"),
                    )
                )
                continue

            val = metric.metric_value
            t_min = rule["target_min"]
            t_max = rule["target_max"]

            if t_min <= val <= t_max:
                observations.append(
                    ObservationResult(
                        observation_key=f"{metric_key}_within_range",
                        metric_name=metric_key,
                        observed_result=f"{rule['label']} measured {val} {rule['unit']} (within configurable reference band {t_min}–{t_max}).",
                        rule_reference=f"{rule['rule_id']}: {rule['source']}",
                        recommendation_text="Maintain current movement pattern; review with coach to confirm match-context suitability.",
                        category="WITHIN_REFERENCE",
                        confidence=metric.confidence,
                        is_confirmed=True,
                        focus_area_key=rule.get("focus_area_key"),
                    )
                )
            else:
                direction = "above" if val > t_max else "below"
                observations.append(
                    ObservationResult(
                        observation_key=f"{metric_key}_out_of_range",
                        metric_name=metric_key,
                        observed_result=f"{rule['label']} measured {val} {rule['unit']}, {direction} configurable reference band ({t_min}–{t_max}).",
                        rule_reference=f"{rule['rule_id']}: {rule['source']}",
                        recommendation_text=self._mapped_guidance(metric_key, direction),
                        category="FOCUS_OPPORTUNITY",
                        confidence=metric.confidence,
                        is_confirmed=True,
                        focus_area_key=rule.get("focus_area_key"),
                    )
                )

        return observations

    @staticmethod
    def _mapped_guidance(metric_key: str, direction: str) -> str:
        guidance = {
            "front_knee_angle": "Practice controlled front-foot stride-and-brace holds to keep the front knee softly flexed rather than locked or collapsing.",
            "knee_angle_variation": "Use balance-beam shadow drives and pause-at-impact drills to reduce unwanted knee oscillation.",
            "head_position_variation": "Perform eyes-level drop-feed drills focusing on keeping the head steady over the front knee at impact.",
            "shoulder_alignment_angle": "Work on target-line top-hand lead drills to prevent excessive shoulder dip or pull-away.",
            "stride_consistency": "Use cone-marked front-foot stride targets to standardize stride length relative to your stance.",
            "body_balance_indicator": "Practice single-leg stability holds and slow-motion shadow drives to keep head aligned over your base.",
            "hip_rotation_indicator": "Rehearse weight-transfer shadow swings from side-on setup through front-foot plant.",
        }
        return guidance.get(
            metric_key,
            f"Observed value is {direction} the reference band; review video frames with your coach.",
        )
