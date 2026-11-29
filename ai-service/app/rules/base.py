"""Extensible interface for sport-activity evaluation rule modules."""

from abc import ABC, abstractmethod
from typing import Dict, List, Optional, Any
from app.schemas.models import MetricResult, ObservationResult


class SportActivityEvaluator(ABC):
    sport_name: str
    activity_name: str
    is_implemented: bool = False

    @abstractmethod
    def evaluate(
        self,
        metrics: List[MetricResult],
        custom_thresholds: Optional[Dict[str, Dict[str, float]]] = None,
    ) -> List[ObservationResult]:
        raise NotImplementedError
