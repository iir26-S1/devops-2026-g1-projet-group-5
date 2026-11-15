from __future__ import annotations

from dataclasses import dataclass
from typing import Literal

MODEL_VERSION = "content-tfidf-1.1.0"

MIN_LEVEL = 1
MAX_LEVEL = 5
MAX_OBSERVABLE_DEFICIT = MAX_LEVEL - MIN_LEVEL

Severity = Literal["CRITICAL", "MODERATE", "LOW"]

CRITICAL_DEFICIT_THRESHOLD = 2
MODERATE_DEFICIT_THRESHOLD = 1

SEVERITY_WEIGHTS: dict[str, float] = {
    "CRITICAL": 1.0,
    "MODERATE": 0.7,
    "LOW": 0.4,
}

# Ordering floor and span of the continuous severity weight. The weight maps the
# normalized deficit monotonically into [0.55, 1.0] so deeper deficits rank above
# shallower deficits of the same severity class.
SEVERITY_WEIGHT_FLOOR = 0.55
SEVERITY_WEIGHT_SPAN = 0.45


def severity_weight(gap_score: float) -> float:
    bounded = min(max(gap_score, 0.0), 1.0)
    return round(SEVERITY_WEIGHT_FLOOR + SEVERITY_WEIGHT_SPAN * bounded, 4)

DIFFICULTY_RANK: dict[str, int] = {
    "BEGINNER": 1,
    "INTERMEDIATE": 2,
    "ADVANCED": 3,
}


@dataclass(frozen=True)
class Assessment:
    skill_id: int
    skill_name: str | None
    current_level: int
    target_level: int


@dataclass(frozen=True)
class Gap:
    skill_id: int
    skill_name: str | None
    current_level: int
    target_level: int
    deficit: int
    severity: Severity
    gap_score: float


def severity_for_deficit(deficit: int) -> Severity:
    if deficit >= CRITICAL_DEFICIT_THRESHOLD:
        return "CRITICAL"
    if deficit >= MODERATE_DEFICIT_THRESHOLD:
        return "MODERATE"
    return "LOW"


def compute_gaps(assessments: list[Assessment]) -> list[Gap]:
    gaps: list[Gap] = []
    for assessment in assessments:
        deficit = assessment.target_level - assessment.current_level
        if deficit <= 0:
            continue
        gaps.append(
            Gap(
                skill_id=assessment.skill_id,
                skill_name=assessment.skill_name,
                current_level=assessment.current_level,
                target_level=assessment.target_level,
                deficit=deficit,
                severity=severity_for_deficit(deficit),
                gap_score=round(deficit / MAX_OBSERVABLE_DEFICIT, 4),
            )
        )
    gaps.sort(key=lambda gap: (-gap.deficit, gap.skill_id))
    return gaps


def readiness_index(assessments: list[Assessment]) -> float:
    required = 0
    achieved = 0
    for assessment in assessments:
        required += assessment.target_level
        achieved += min(assessment.current_level, assessment.target_level)
    if required == 0:
        return 0.0
    return round(achieved / required, 4)
