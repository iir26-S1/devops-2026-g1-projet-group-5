import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable, map } from 'rxjs';
import { environment } from '../../../environments/environment';
import { CompetencyLevel } from '../domain/competency.types';
import {
  CurriculumMilestone,
  LearningCurriculum,
  MilestoneAccessBadge,
  MilestoneCompletionRequest,
  RecommendationSource,
  ResourceDifficulty,
} from '../domain/learning-curriculum.models';

@Injectable({ providedIn: 'root' })
export class LearningCurriculumApiService {
  private readonly http = inject(HttpClient);
  private readonly base = environment.apiUrl;

  generate(maxRecommendations: number): Observable<LearningCurriculum> {
    return this.http
      .post<unknown>(`${this.base}/learners/me/learning-path/curriculum`, { maxRecommendations })
      .pipe(map(validateLearningCurriculum));
  }

  getActive(): Observable<LearningCurriculum> {
    return this.http
      .get<unknown>(`${this.base}/learners/me/learning-path/curriculum/active`)
      .pipe(map(validateLearningCurriculum));
  }

  setMilestoneCompletion(
    milestoneId: number,
    request: MilestoneCompletionRequest
  ): Observable<LearningCurriculum> {
    return this.http
      .put<unknown>(`${this.base}/learners/me/learning-path/curriculum/milestones/${milestoneId}`, request)
      .pipe(map(validateLearningCurriculum));
  }
}

const ACCESS_BADGES: readonly MilestoneAccessBadge[] = ['FREE', 'PAID', 'SUBSCRIPTION'];
const DIFFICULTIES: readonly ResourceDifficulty[] = ['BEGINNER', 'INTERMEDIATE', 'ADVANCED'];
const RECOMMENDATION_SOURCES: readonly RecommendationSource[] = ['ML_MODEL', 'RULE_ENGINE'];

function validateLearningCurriculum(value: unknown): LearningCurriculum {
  if (
    !isRecord(value) ||
    !isPositiveInteger(value['curriculumId']) ||
    !isPositiveInteger(value['targetJobId']) ||
    !isNonBlankString(value['targetJobTitle']) ||
    !isDateTime(value['generatedAt']) ||
    !isOneOf(value['recommendationSource'], RECOMMENDATION_SOURCES) ||
    (value['modelStatus'] !== 'ONLINE' && value['modelStatus'] !== 'UNAVAILABLE') ||
    !isNonBlankString(value['modelVersion']) ||
    !isNonNegativeInteger(value['completedMilestones']) ||
    !isPositiveInteger(value['totalMilestones']) ||
    !isIntegerInRange(value['progressPercentage'], 0, 100) ||
    value['completedMilestones'] > value['totalMilestones'] ||
    !Array.isArray(value['milestones'])
  ) {
    throw contractViolation();
  }

  const milestones = value['milestones'].map(validateMilestone);
  if (milestones.length !== value['totalMilestones']) {
    throw contractViolation();
  }
  if (milestones.filter((milestone) => milestone.completed).length !== value['completedMilestones']) {
    throw contractViolation();
  }

  return {
    curriculumId: value['curriculumId'],
    targetJobId: value['targetJobId'],
    targetJobTitle: value['targetJobTitle'],
    generatedAt: value['generatedAt'],
    recommendationSource: value['recommendationSource'],
    modelStatus: value['modelStatus'],
    modelVersion: value['modelVersion'],
    completedMilestones: value['completedMilestones'],
    totalMilestones: value['totalMilestones'],
    progressPercentage: value['progressPercentage'],
    milestones,
  };
}

function validateMilestone(value: unknown): CurriculumMilestone {
  if (
    !isRecord(value) ||
    !isPositiveInteger(value['milestoneId']) ||
    !isPositiveInteger(value['order']) ||
    !isPositiveInteger(value['resourceId']) ||
    !isNonBlankString(value['title']) ||
    !isNonBlankString(value['provider']) ||
    !isHttpUrl(value['resourceUrl']) ||
    !isOneOf(value['accessBadge'], ACCESS_BADGES) ||
    !isPositiveInteger(value['estimatedHours']) ||
    !isOneOf(value['difficulty'], DIFFICULTIES) ||
    !isPositiveInteger(value['targetSkillId']) ||
    !isNonBlankString(value['targetSkillName']) ||
    !isOptionalCompetencyLevel(value['observedLevel']) ||
    !isCompetencyLevel(value['targetLevel']) ||
    typeof value['completed'] !== 'boolean' ||
    !isOptionalDateTime(value['completedAt']) ||
    (value['completed'] && value['completedAt'] === null)
  ) {
    throw contractViolation();
  }

  return {
    milestoneId: value['milestoneId'],
    order: value['order'],
    resourceId: value['resourceId'],
    title: value['title'],
    provider: value['provider'],
    resourceUrl: value['resourceUrl'],
    accessBadge: value['accessBadge'],
    estimatedHours: value['estimatedHours'],
    difficulty: value['difficulty'],
    targetSkillId: value['targetSkillId'],
    targetSkillName: value['targetSkillName'],
    observedLevel: (value['observedLevel'] ?? null) as CompetencyLevel | null,
    targetLevel: value['targetLevel'],
    completed: value['completed'],
    completedAt: (value['completedAt'] ?? null) as string | null,
  };
}

function contractViolation(): Error {
  return new Error('Learning curriculum response violated the learning curriculum contract.');
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function isPositiveInteger(value: unknown): value is number {
  return typeof value === 'number' && Number.isInteger(value) && value > 0;
}

function isNonNegativeInteger(value: unknown): value is number {
  return typeof value === 'number' && Number.isInteger(value) && value >= 0;
}

function isIntegerInRange(value: unknown, minimum: number, maximum: number): value is number {
  return (
    typeof value === 'number' &&
    Number.isInteger(value) &&
    value >= minimum &&
    value <= maximum
  );
}

function isNonBlankString(value: unknown): value is string {
  return typeof value === 'string' && value.trim().length > 0;
}

function isDateTime(value: unknown): value is string {
  return isNonBlankString(value) && Number.isFinite(Date.parse(value));
}

function isHttpUrl(value: unknown): value is string {
  if (!isNonBlankString(value)) {
    return false;
  }
  try {
    const url = new URL(value);
    return url.protocol === 'https:' || url.protocol === 'http:';
  } catch {
    return false;
  }
}

function isOneOf<T extends string>(value: unknown, allowed: readonly T[]): value is T {
  return typeof value === 'string' && (allowed as readonly string[]).includes(value);
}

function isCompetencyLevel(value: unknown): value is CompetencyLevel {
  return isIntegerInRange(value, 1, 5);
}

function isOptionalCompetencyLevel(value: unknown): value is CompetencyLevel | null | undefined {
  return value === null || value === undefined || isCompetencyLevel(value);
}

function isOptionalDateTime(value: unknown): value is string | null | undefined {
  return value === null || value === undefined || isDateTime(value);
}
