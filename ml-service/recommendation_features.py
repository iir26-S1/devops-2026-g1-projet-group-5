"""Recommendation feature construction for the ONNX recommender.

The eight features must match ``mlops/training/train_recommender.py`` exactly, in order:

    current_level, target_level, deficit, difficulty_num,
    bloom_num, prerequisite_met, level_diff_gap, bloom_deficit_ratio

Every value comes from the request or from the course catalog. No level is invented: when
a learner's level or the learner's own skill set is missing, the request is rejected.
"""

from __future__ import annotations

from dataclasses import dataclass
from typing import Any

MIN_LEVEL = 1
MAX_LEVEL = 5

FEATURE_NAMES: tuple[str, ...] = (
    "current_level",
    "target_level",
    "deficit",
    "difficulty_num",
    "bloom_num",
    "prerequisite_met",
    "level_diff_gap",
    "bloom_deficit_ratio",
)

DIFFICULTY_MAP: dict[str, float] = {"BEGINNER": 1.0, "INTERMEDIATE": 2.0, "ADVANCED": 3.0}

BLOOM_MAP: dict[str, float] = {
    "L1_REMEMBER": 1.0,
    "L2_UNDERSTAND": 2.0,
    "L3_APPLY": 3.0,
    "L4_ANALYZE": 4.0,
    "L5_EVALUATE": 5.0,
}

PREREQUISITE_NONE = "NONE"
SKILL_SEPARATOR = ";"


class FeatureConstructionError(ValueError):
    """Raised when catalogue metadata cannot produce the eight model features."""


@dataclass(frozen=True)
class SkillLevel:
    """A learner's measured level and its target for one competency."""

    skill_id: int
    current_level: int
    target_level: int

    def __post_init__(self) -> None:
        for name, value in (
            ("currentLevel", self.current_level),
            ("targetLevel", self.target_level),
        ):
            if isinstance(value, bool) or not isinstance(value, int):
                raise FeatureConstructionError(f"{name} must be an integer level")
            if not MIN_LEVEL <= value <= MAX_LEVEL:
                raise FeatureConstructionError(
                    f"{name} must be within [{MIN_LEVEL}, {MAX_LEVEL}], received {value}"
                )
        if self.current_level > self.target_level:
            raise FeatureConstructionError(
                f"currentLevel ({self.current_level}) cannot exceed targetLevel ({self.target_level})"
            )

    @property
    def deficit(self) -> int:
        return self.target_level - self.current_level


def parse_skill_list(raw: Any) -> list[str]:
    """Split a semicolon-separated catalogue field into trimmed skill names."""

    if raw is None:
        return []
    text = str(raw)
    return [part.strip() for part in text.split(SKILL_SEPARATOR) if part.strip()]


def prerequisite_satisfied(
    course_prerequisite_skills: Any,
    learner_skills: set[str],
) -> float:
    """Return 1.0 when no prerequisite exists or one is met, else 0.0.

    Mirrors the training rule: ``prereq_met = 1 if (no prereqs or any prereq in learner
    skills) else 0``. Names are compared case-insensitively against the learner's skills,
    which the caller supplies; nothing is assumed about skills the learner may have.
    """

    prerequisites = [
        name for name in parse_skill_list(course_prerequisite_skills)
        if name.upper() != PREREQUISITE_NONE
    ]
    if not prerequisites:
        return 1.0

    normalized = {name.lower() for name in learner_skills}
    return 1.0 if any(name.lower() in normalized for name in prerequisites) else 0.0


def build_feature_vector(
    skill: SkillLevel,
    course: dict[str, Any],
    learner_skills: set[str],
) -> list[float]:
    """Build one eight-element feature row for ``(skill, course)``.

    Order and meaning follow ``FEATURE_NAMES`` precisely. A catalogue row with an unknown
    difficulty or Bloom level is rejected rather than defaulted, because a silent default
    would feed the model a value it was never trained on for that course.
    """

    difficulty = str(course.get("difficulty", "")).strip().upper()
    bloom = str(course.get("bloom_level", "")).strip().upper()

    if difficulty not in DIFFICULTY_MAP:
        raise FeatureConstructionError(
            f"Course {course.get('id')} has unsupported difficulty '{course.get('difficulty')}'"
        )
    if bloom not in BLOOM_MAP:
        raise FeatureConstructionError(
            f"Course {course.get('id')} has unsupported bloom_level '{course.get('bloom_level')}'"
        )

    current_level = float(skill.current_level)
    target_level = float(skill.target_level)
    deficit = float(skill.deficit)
    difficulty_num = DIFFICULTY_MAP[difficulty]
    bloom_num = BLOOM_MAP[bloom]
    prerequisite_met = prerequisite_satisfied(course.get("prerequisite_skills"), learner_skills)

    level_diff_gap = abs(current_level - difficulty_num)
    bloom_deficit_ratio = bloom_num / max(1.0, deficit)

    return [
        current_level,
        target_level,
        deficit,
        difficulty_num,
        bloom_num,
        prerequisite_met,
        level_diff_gap,
        bloom_deficit_ratio,
    ]