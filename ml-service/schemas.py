from pydantic import BaseModel, Field, field_validator, model_validator

from recommendation_features import MAX_LEVEL, MIN_LEVEL

class HealthStatus(BaseModel):
    status: str
    modelVersion: str


class SkillInput(BaseModel):
    skillId: int
    skillName: str = Field(..., min_length=1)
    currentScore: float = Field(..., ge=0.0, le=100.0)
    requiredScore: float = Field(..., ge=0.0, le=100.0)

    @field_validator("skillName")
    @classmethod
    def validate_skill_name(cls, value: str) -> str:
        if not value.strip():
            raise ValueError("Skill name must not be blank")
        return value


class PriorityGapItem(BaseModel):
    skillId: int
    skillName: str
    severity: str
    gapScore: float


class GapPredictionRequest(BaseModel):
    learnerId: int
    targetJobId: int
    skillAssessments: list[SkillInput]


class GapPredictionResponse(BaseModel):
    learnerId: int
    targetJobId: int
    overallReadinessIndex: float
    priorityGaps: list[PriorityGapItem]


class SkillLevelInput(BaseModel):
    """A priority competency with the learner's measured and target levels (1-5)."""

    skillId: int = Field(..., gt=0)
    skillName: str = Field(..., min_length=1)
    currentLevel: int = Field(..., ge=MIN_LEVEL, le=MAX_LEVEL)
    targetLevel: int = Field(..., ge=MIN_LEVEL, le=MAX_LEVEL)


class LearningPathRequest(BaseModel):
    learnerId: int = Field(..., gt=0)
    prioritySkills: list[SkillLevelInput] = Field(
        ...,
        description=(
            "Priority competencies with measured and target levels. Required: a "
            "recommendation cannot be produced without knowing the learner's profile."
        ),
    )
    learnerSkills: list[str] = Field(
        ...,
        description=(
            "Skill names the learner already holds. Required and explicit: an empty list "
            "means the learner holds none, which is different from not knowing. Omitting "
            "it is rejected because prerequisite_met would otherwise be fabricated."
        ),
    )
    maxRecommendations: int = Field(default=5, ge=1, le=50)

    @model_validator(mode="after")
    def validate_skills(self) -> "LearningPathRequest":
        seen: set[int] = set()
        duplicates: list[int] = []
        for entry in self.prioritySkills:
            if entry.skillId in seen:
                duplicates.append(entry.skillId)
            seen.add(entry.skillId)
            if entry.currentLevel > entry.targetLevel:
                raise ValueError(
                    f"Skill {entry.skillId}: currentLevel {entry.currentLevel} cannot exceed "
                    f"targetLevel {entry.targetLevel}"
                )
        if duplicates:
            raise ValueError(f"Duplicate priority skills: {sorted(set(duplicates))}")

        if any(not name.strip() for name in self.learnerSkills) or any(
            not entry.skillName.strip() for entry in self.prioritySkills
        ):
            raise ValueError("Skill names must not be blank")

        return self


class CourseRecommendation(BaseModel):
    courseId: str
    title: str
    provider: str
    targetSkillId: int
    estimatedHours: int
    difficulty: str
    confidenceScore: float
    targetSkills: list[str] = Field(
        ...,
        description=(
            "Competency names the catalog declares for the course, in catalog order. "
            "The list identifies the competencies the course covers; its order carries no "
            "meaning and implies no prerequisite relationship. An empty list means the "
            "catalog declares no competency."
        ),
    )


class LearningPathResponse(BaseModel):
    learnerId: int
    recommendationSource: str
    modelStatus: str
    modelVersion: str
    recommendations: list[CourseRecommendation]


