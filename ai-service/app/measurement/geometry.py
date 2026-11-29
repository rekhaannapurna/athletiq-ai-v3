"""2D vector geometry and normalized biomechanical coordinate utilities.

Mathematical formulas are documented explicitly in docs/ARCHITECTURE.md.
"""

import math
from typing import Optional, Tuple


def calculate_joint_angle(
    a: Optional[Tuple[float, float]],
    b: Optional[Tuple[float, float]],
    c: Optional[Tuple[float, float]],
) -> Optional[float]:
    """Calculate angle ABC (in degrees, vertex at B) using clamped cosine rule.

    cos(theta) = ((A - B) . (C - B)) / (|A - B| * |C - B|)
    Clamped to [-1.0, 1.0] before arccos.
    Returns None if any point is missing or vector norms are degenerate.
    """
    if a is None or b is None or c is None:
        return None

    ux = a[0] - b[0]
    uy = a[1] - b[1]
    vx = c[0] - b[0]
    vy = c[1] - b[1]

    norm_u = math.hypot(ux, uy)
    norm_v = math.hypot(vx, vy)
    if norm_u < 1e-6 or norm_v < 1e-6:
        return None

    dot = ux * vx + uy * vy
    cos_theta = dot / (norm_u * norm_v)
    cos_clamped = max(-1.0, min(1.0, cos_theta))
    angle_rad = math.acos(cos_clamped)
    return round(math.degrees(angle_rad), 2)


def euclidean_distance(
    p1: Optional[Tuple[float, float]],
    p2: Optional[Tuple[float, float]],
) -> Optional[float]:
    if p1 is None or p2 is None:
        return None
    return math.hypot(p1[0] - p2[0], p1[1] - p2[1])


def midpoint(
    p1: Optional[Tuple[float, float]],
    p2: Optional[Tuple[float, float]],
) -> Optional[Tuple[float, float]]:
    if p1 is None or p2 is None:
        return None
    return ((p1[0] + p2[0]) / 2.0, (p1[1] + p2[1]) / 2.0)


def segment_tilt_degrees(
    p1: Optional[Tuple[float, float]],
    p2: Optional[Tuple[float, float]],
) -> Optional[float]:
    """Absolute acute angle (0..90 deg) of segment p1->p2 relative to horizontal image axis."""
    if p1 is None or p2 is None:
        return None
    dx = abs(p2[0] - p1[0])
    dy = abs(p2[1] - p1[1])
    if dx < 1e-6 and dy < 1e-6:
        return None
    return round(math.degrees(math.atan2(dy, dx)), 2)
