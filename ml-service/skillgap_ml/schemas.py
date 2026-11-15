from __future__ import annotations

from datetime import datetime
from typing import Literal

from pydantic import BaseModel, Field

Severity = Literal["CRITICAL", "MODERATE", "LOW"]
Difficulty = Literal["BEGINNER", "INTERMEDIATE", "ADVANCED"]


class HealthStatus(BaseModel):
    status: str
    modelVersion: str


class SkillAssessment(BaseModel):
    skillId: int = Field(gt=0)
    skillName: str | None = None
    currentLevel: int = Field(ge=1, le=5)
    targetLevel: int = Field(ge=1, le=5)


class GapPredictionRequest(BaseModel):
    learnerId: int
    targetJobId: int
    skillAssessments: list[SkillAssessment] = Field(min_length=1)


class PriorityGapResponse(BaseModel):
    skillId: int
    skillName: str | None = None
    currentLevel: int
    targetLevel: int
    deficit: int
    severity: Severity
    gapScore: float


class GapPredictionResponse(BaseModel):
    learnerId: int
    targetJobId: int
    overallReadinessIndex: float
    priorityGaps: list[PriorityGapResponse]


class PriorityGapInput(BaseModel):
    skillId: int = Field(gt=0)
    skillName: str | None = None
    currentLevel: int = Field(ge=1, le=5)
    targetLevel: int = Field(ge=1, le=5)
    severity: Severity
    gapScore: float = Field(ge=0, le=1)


class ResourceCandidateSkill(BaseModel):
    skillId: int
    name: str


class ResourceCandidate(BaseModel):
    resourceId: int = Field(gt=0)
    title: str = Field(min_length=1)
    provider: str = Field(min_length=1)
    url: str = Field(min_length=1)
    description: str | None = None
    type: str = Field(min_length=1)
    difficulty: Difficulty
    language: str = Field(min_length=2, max_length=8)
    accessType: str = Field(min_length=1)
    estimatedHours: int = Field(ge=1)
    skills: list[ResourceCandidateSkill]


class LearningPathRequest(BaseModel):
    learnerId: int
    targetJobId: int
    priorityGaps: list[PriorityGapInput] = Field(min_length=1)
    resourceCandidates: list[ResourceCandidate] = Field(min_length=1)
    maxRecommendations: int = Field(default=5, ge=1, le=20)


class ModuleRecommendation(BaseModel):
    resourceId: int
    title: str
    provider: str
    url: str
    resourceType: str
    difficulty: Difficulty
    language: str
    accessType: str
    targetSkillId: int
    targetSkillName: str | None = None
    estimatedHours: int
    relevanceScore: float
    confidenceScore: float
    justification: str


class LearningPathResponse(BaseModel):
    learnerId: int
    targetJobId: int
    recommendationSource: Literal["ML_MODEL"]
    modelStatus: Literal["ONLINE"]
    modelVersion: str
    modelArtifactFingerprint: str
    generatedAt: datetime
    recommendations: list[ModuleRecommendation]