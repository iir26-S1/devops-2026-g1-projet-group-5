import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { environment } from '../../../environments/environment';
import { UserResponse, UserRole } from '../../features/auth/data-access/auth.models';
import { AssessmentResultResponse, SkillScore } from '../domain/assessment-results.models';
import { ActiveAssessmentSessionResponse } from '../domain/assessment-session.models';
import { JobDetail, SkillExpectation } from '../domain/framework.models';
import {
  DashboardAssessmentAnalytics,
  DashboardAssessmentSummary,
  DashboardLearningModule,
  DashboardLearningPathSummary,
  DashboardMilestone,
  DashboardOnboardingState,
  LearnerDashboardResponse,
  LearningModuleDifficulty,
  LearningPathAvailability,
  TargetProfessionStatus,
} from '../domain/learner-dashboard.models';
import { validateAssessmentResult } from './assessment-results-api.service';

const ONBOARDING_STATES: readonly DashboardOnboardingState[] = [
  'SELECT_TARGET_PROFESSION',
  'START_FIRST_ASSESSMENT',
  'RESUME_FIRST_ASSESSMENT',
  'ACTIVE_ANALYTICS',
];

const TARGET_PROFESSION_STATUSES: readonly TargetProfessionStatus[] = ['NONE', 'ACTIVE', 'ARCHIVED'];

const LEARNING_PATH_AVAILABILITIES: readonly LearningPathAvailability[] = ['AVAILABLE', 'UNAVAILABLE'];

const MODULE_DIFFICULTIES: readonly LearningModuleDifficulty[] = [
  'BEGINNER',
  'INTERMEDIATE',
  'ADVANCED',
];

const USER_ROLES: readonly UserRole[] = ['LEARNER', 'ADMIN'];

@Injectable({ providedIn: 'root' })
export class LearnerDashboardApiService {
  private readonly http = inject(HttpClient);
  private readonly base = environment.apiUrl;

  getDashboard(): Observable<LearnerDashboardResponse> {
    return this.http
      .get<unknown>(`${this.base}/learners/me/dashboard`)
      .pipe(map((payload) => validateLearnerDashboard(payload)));
  }
}

export function validateLearnerDashboard(payload: unknown): LearnerDashboardResponse {
  if (!isRecord(payload)) {
    throw contractViolation();
  }

  const learner = validateLearner(payload['learner']);
  const onboardingState = requireEnum(
    payload['onboardingState'],
    ONBOARDING_STATES,
    'onboardingState'
  );
  const targetProfessionStatus = requireEnum(
    payload['targetProfessionStatus'],
    TARGET_PROFESSION_STATUSES,
    'targetProfessionStatus'
  );
  const targetProfession = validateTargetProfession(payload['targetProfession']);
  const activeSession = validateActiveSession(payload['activeSession']);
  const assessmentAnalytics = validateAssessmentAnalytics(payload['assessmentAnalytics']);
  const learningPath = validateLearningPath(payload['learningPath']);

  if (targetProfessionStatus === 'ACTIVE' && targetProfession === null) {
    throw contractViolation();
  }
  if (targetProfessionStatus !== 'ACTIVE' && targetProfession !== null) {
    throw contractViolation();
  }
  if (onboardingState === 'ACTIVE_ANALYTICS' && assessmentAnalytics === null) {
    throw contractViolation();
  }
  if (onboardingState === 'RESUME_FIRST_ASSESSMENT' && activeSession === null) {
    throw contractViolation();
  }

  return {
    learner,
    onboardingState,
    targetProfessionStatus,
    targetProfession,
    activeSession,
    assessmentAnalytics,
    learningPath,
  };
}

function validateLearner(value: unknown): UserResponse {
  if (
    !isRecord(value) ||
    !isPositiveInteger(value['id']) ||
    !isNonBlankString(value['email']) ||
    !isNonBlankString(value['fullName']) ||
    !isEnumValue(value['role'], USER_ROLES) ||
    !isOptionalPositiveInteger(value['targetJobId'])
  ) {
    throw contractViolation();
  }
  return {
    id: value['id'],
    email: value['email'],
    fullName: value['fullName'],
    role: value['role'],
    targetJobId: value['targetJobId'] ?? null,
  };
}

function validateTargetProfession(value: unknown): JobDetail | null {
  if (value === null || value === undefined) {
    return null;
  }
  if (
    !isRecord(value) ||
    !isPositiveInteger(value['id']) ||
    !isNonBlankString(value['title']) ||
    !isOptionalString(value['description']) ||
    !isNonBlankString(value['category']) ||
    typeof value['active'] !== 'boolean' ||
    !Array.isArray(value['skills'])
  ) {
    throw contractViolation();
  }

  const skills: SkillExpectation[] = [];
  const skillIds = new Set<number>();
  for (const skill of value['skills']) {
    if (
      !isRecord(skill) ||
      !isPositiveInteger(skill['skillId']) ||
      !isNonBlankString(skill['name']) ||
      !isMasteryLevel(skill['targetLevel']) ||
      skillIds.has(skill['skillId'])
    ) {
      throw contractViolation();
    }
    skillIds.add(skill['skillId']);
    skills.push({
      skillId: skill['skillId'],
      name: skill['name'],
      targetLevel: skill['targetLevel'],
    });
  }

  return {
    id: value['id'],
    title: value['title'],
    description: value['description'] ?? null,
    category: value['category'],
    active: value['active'],
    skills,
  };
}

function validateActiveSession(value: unknown): ActiveAssessmentSessionResponse | null {
  if (value === null || value === undefined) {
    return null;
  }
  if (
    !isRecord(value) ||
    !isPositiveInteger(value['assessmentId']) ||
    !isPositiveInteger(value['jobId']) ||
    !isNonBlankString(value['targetJobTitle']) ||
    !isDateTime(value['startedAt']) ||
    !isPositiveInteger(value['questionBudget']) ||
    !isNonNegativeInteger(value['answeredQuestionCount']) ||
    value['answeredQuestionCount'] > value['questionBudget']
  ) {
    throw contractViolation();
  }
  return {
    assessmentId: value['assessmentId'],
    jobId: value['jobId'],
    targetJobTitle: value['targetJobTitle'],
    startedAt: value['startedAt'],
    questionBudget: value['questionBudget'],
    answeredQuestionCount: value['answeredQuestionCount'],
  };
}

function validateAssessmentAnalytics(value: unknown): DashboardAssessmentAnalytics | null {
  if (value === null || value === undefined) {
    return null;
  }
  if (
    !isRecord(value) ||
    !isPositiveInteger(value['completedAssessmentsCount']) ||
    !isOptionalNumberInRange(value['previousReadinessIndex'], 0, 1) ||
    !isOptionalNumberInRange(value['readinessDelta'], -1, 1) ||
    !Array.isArray(value['prioritySkills']) ||
    !Array.isArray(value['recentAssessments'])
  ) {
    throw contractViolation();
  }

  const latestAssessment: AssessmentResultResponse = validateAssessmentResult(
    value['latestAssessment']
  );

  const prioritySkills: SkillScore[] = [];
  for (const score of value['prioritySkills']) {
    if (!isRecord(score) || !isNonBlankString(score['skillName'])) {
      throw contractViolation();
    }
    const matched = latestAssessment.skillScores.find(
      (candidate) => candidate.skillId === score['skillId']
    );
    if (!matched || matched.gap >= 0) {
      throw contractViolation();
    }
    prioritySkills.push(matched);
  }

  const recentAssessments: DashboardAssessmentSummary[] = [];
  for (const summary of value['recentAssessments']) {
    recentAssessments.push(validateAssessmentSummary(summary));
  }
  if (recentAssessments.length > value['completedAssessmentsCount']) {
    throw contractViolation();
  }

  const previousReadinessIndex = value['previousReadinessIndex'] ?? null;
  const readinessDelta = value['readinessDelta'] ?? null;
  if ((previousReadinessIndex === null) !== (readinessDelta === null)) {
    throw contractViolation();
  }
  if (readinessDelta !== null && previousReadinessIndex !== null) {
    const expectedDelta = roundToFourDecimals(
      latestAssessment.overallReadinessIndex - previousReadinessIndex
    );
    if (Math.abs(expectedDelta - readinessDelta) > 0.0001) {
      throw contractViolation();
    }
  }

  return {
    completedAssessmentsCount: value['completedAssessmentsCount'],
    latestAssessment,
    previousReadinessIndex,
    readinessDelta,
    prioritySkills,
    recentAssessments,
  };
}

function validateAssessmentSummary(value: unknown): DashboardAssessmentSummary {
  if (
    !isRecord(value) ||
    !isPositiveInteger(value['assessmentId']) ||
    !isPositiveInteger(value['targetJobId']) ||
    !isNonBlankString(value['targetJobTitle']) ||
    !isDateTime(value['completedAt']) ||
    !isPositiveInteger(value['questionCount']) ||
    !isNumberInRange(value['overallScorePercent'], 0, 100) ||
    !isNumberInRange(value['overallReadinessIndex'], 0, 1) ||
    !isNonNegativeInteger(value['criticalGapsCount']) ||
    !isNonNegativeInteger(value['moderateGapsCount']) ||
    !isNonNegativeInteger(value['metBenchmarksCount'])
  ) {
    throw contractViolation();
  }
  return {
    assessmentId: value['assessmentId'],
    targetJobId: value['targetJobId'],
    targetJobTitle: value['targetJobTitle'],
    completedAt: value['completedAt'],
    questionCount: value['questionCount'],
    overallScorePercent: value['overallScorePercent'],
    overallReadinessIndex: value['overallReadinessIndex'],
    criticalGapsCount: value['criticalGapsCount'],
    moderateGapsCount: value['moderateGapsCount'],
    metBenchmarksCount: value['metBenchmarksCount'],
  };
}

function validateLearningPath(value: unknown): DashboardLearningPathSummary {
  if (
    !isRecord(value) ||
    !isEnumValue(value['availability'], LEARNING_PATH_AVAILABILITIES) ||
    !isNonBlankString(value['statusDetail']) ||
    !isOptionalNumberInRange(value['completionPercent'], 0, 100) ||
    !isNonNegativeInteger(value['completedModulesCount']) ||
    !isNonNegativeInteger(value['totalModulesCount']) ||
    !Array.isArray(value['activeModules']) ||
    !Array.isArray(value['nextMilestones'])
  ) {
    throw contractViolation();
  }

  const activeModules: DashboardLearningModule[] = [];
  for (const module of value['activeModules']) {
    activeModules.push(validateLearningModule(module));
  }

  const nextMilestones: DashboardMilestone[] = [];
  for (const milestone of value['nextMilestones']) {
    nextMilestones.push(validateMilestone(milestone));
  }

  if (value['completedModulesCount'] > value['totalModulesCount']) {
    throw contractViolation();
  }
  if (value['availability'] === 'UNAVAILABLE' && activeModules.length > 0) {
    throw contractViolation();
  }

  return {
    availability: value['availability'],
    statusDetail: value['statusDetail'],
    completionPercent: value['completionPercent'] ?? null,
    completedModulesCount: value['completedModulesCount'],
    totalModulesCount: value['totalModulesCount'],
    activeModules,
    nextMilestones,
  };
}

function validateLearningModule(value: unknown): DashboardLearningModule {
  if (
    !isRecord(value) ||
    !isNonBlankString(value['moduleId']) ||
    !isNonBlankString(value['title']) ||
    !isPositiveInteger(value['skillId']) ||
    !isNonBlankString(value['skillName']) ||
    !isOptionalString(value['provider']) ||
    !isEnumValue(value['difficulty'], MODULE_DIFFICULTIES) ||
    typeof value['completed'] !== 'boolean'
  ) {
    throw contractViolation();
  }
  return {
    moduleId: value['moduleId'],
    title: value['title'],
    skillId: value['skillId'],
    skillName: value['skillName'],
    provider: value['provider'] ?? null,
    difficulty: value['difficulty'],
    completed: value['completed'],
  };
}

function validateMilestone(value: unknown): DashboardMilestone {
  if (
    !isRecord(value) ||
    !isPositiveInteger(value['competencyId']) ||
    !isNonBlankString(value['competencyName']) ||
    !isMasteryLevel(value['targetLevel']) ||
    !isOptionalMasteryLevel(value['observedLevel']) ||
    !isNonNegativeInteger(value['completedResourcesCount']) ||
    !isNonNegativeInteger(value['totalResourcesCount']) ||
    value['completedResourcesCount'] > value['totalResourcesCount']
  ) {
    throw contractViolation();
  }
  return {
    competencyId: value['competencyId'],
    competencyName: value['competencyName'],
    targetLevel: value['targetLevel'],
    observedLevel: value['observedLevel'] ?? null,
    completedResourcesCount: value['completedResourcesCount'],
    totalResourcesCount: value['totalResourcesCount'],
  };
}

function requireEnum<T extends string>(
  value: unknown,
  allowed: readonly T[],
  field: string
): T {
  if (!isEnumValue(value, allowed)) {
    throw new Error(`Learner dashboard response violated the contract at "${field}".`);
  }
  return value;
}

function contractViolation(): Error {
  return new Error('Learner dashboard response violated the analytics contract.');
}

function roundToFourDecimals(value: number): number {
  return Math.round(value * 10000) / 10000;
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function isEnumValue<T extends string>(value: unknown, allowed: readonly T[]): value is T {
  return typeof value === 'string' && (allowed as readonly string[]).includes(value);
}

function isPositiveInteger(value: unknown): value is number {
  return typeof value === 'number' && Number.isInteger(value) && value > 0;
}

function isNonNegativeInteger(value: unknown): value is number {
  return typeof value === 'number' && Number.isInteger(value) && value >= 0;
}

function isOptionalPositiveInteger(value: unknown): value is number | null | undefined {
  return value === undefined || value === null || isPositiveInteger(value);
}

function isNumberInRange(value: unknown, minimum: number, maximum: number): value is number {
  return (
    typeof value === 'number' &&
    Number.isFinite(value) &&
    value >= minimum &&
    value <= maximum
  );
}

function isOptionalNumberInRange(
  value: unknown,
  minimum: number,
  maximum: number
): value is number | null | undefined {
  return value === undefined || value === null || isNumberInRange(value, minimum, maximum);
}

function isNonBlankString(value: unknown): value is string {
  return typeof value === 'string' && value.trim().length > 0;
}

function isOptionalString(value: unknown): value is string | null | undefined {
  return value === undefined || value === null || isNonBlankString(value);
}

function isDateTime(value: unknown): value is string {
  return isNonBlankString(value) && Number.isFinite(Date.parse(value));
}

function isMasteryLevel(value: unknown): value is 1 | 2 | 3 | 4 | 5 {
  return typeof value === 'number' && Number.isInteger(value) && value >= 1 && value <= 5;
}

function isOptionalMasteryLevel(value: unknown): value is 1 | 2 | 3 | 4 | 5 | null | undefined {
  return value === undefined || value === null || isMasteryLevel(value);
}
