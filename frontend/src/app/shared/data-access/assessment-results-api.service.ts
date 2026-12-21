import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { environment } from '../../../environments/environment';
import {
  AssessmentResultResponse,
  DiagnosticGapSeverity,
  DiagnosticProvenance,
  SkillScore,
} from '../domain/assessment-results.models';

interface AssessmentResultPayload {
  readonly assessmentId: unknown;
  readonly targetJobId: unknown;
  readonly targetJobTitle: unknown;
  readonly completedAt: unknown;
  readonly questionCount: unknown;
  readonly overallScorePercent: unknown;
  readonly overallReadinessIndex: unknown;
  readonly atTargetCount: unknown;
  readonly criticalGapsCount: unknown;
  readonly moderateGapsCount: unknown;
  readonly metBenchmarksCount: unknown;
  readonly provenance?: unknown;
  readonly skillScores: unknown;
}

interface SkillScorePayload {
  readonly skillId: unknown;
  readonly skillName: unknown;
  readonly currentLevel: unknown;
  readonly targetLevel: unknown;
  readonly gap: unknown;
  readonly severity: unknown;
  readonly rationale: unknown;
}

interface ProvenancePayload {
  readonly recommendationId?: unknown;
  readonly recommendationSource: unknown;
  readonly modelStatus: unknown;
  readonly modelVersion?: unknown;
  readonly confidenceScore?: unknown;
  readonly summary?: unknown;
}

@Injectable({ providedIn: 'root' })
export class AssessmentResultsApiService {
  private readonly http = inject(HttpClient);
  private readonly base = environment.apiUrl;

  getResults(assessmentId: number): Observable<AssessmentResultResponse> {
    return this.http
      .get<unknown>(`${this.base}/assessments/${assessmentId}/results`)
      .pipe(map((result) => validateAssessmentResult(result)));
  }

  getHistory(): Observable<readonly AssessmentResultResponse[]> {
    return this.http.get<unknown>(`${this.base}/assessments/history`).pipe(
      map((payload) => {
        if (!Array.isArray(payload)) throw contractViolation();
        return payload.map(validateAssessmentResult);
      })
    );
  }
}

export function validateAssessmentResult(result: unknown): AssessmentResultResponse {
  if (!isAssessmentResultPayload(result)) {
    throw contractViolation();
  }

  if (
    !isPositiveInteger(result.assessmentId) ||
    !isPositiveInteger(result.targetJobId) ||
    !isNonBlankString(result.targetJobTitle) ||
    !isDateTime(result.completedAt) ||
    !isPositiveInteger(result.questionCount) ||
    !isNumberInRange(result.overallScorePercent, 0, 100) ||
    !isNumberInRange(result.overallReadinessIndex, 0, 1) ||
    !isNonNegativeInteger(result.atTargetCount) ||
    !isNonNegativeInteger(result.criticalGapsCount) ||
    !isNonNegativeInteger(result.moderateGapsCount) ||
    !isNonNegativeInteger(result.metBenchmarksCount) ||
    !Array.isArray(result.skillScores)
  ) {
    throw contractViolation();
  }

  let provenance: DiagnosticProvenance | null | undefined;
  if (result.provenance === null) {
    provenance = null;
  } else if (result.provenance !== undefined) {
    validateProvenance(result.provenance);
    provenance = result.provenance;
  }

  const skillIds = new Set<number>();
  const skillScores: SkillScore[] = [];
  for (const score of result.skillScores) {
    validateSkillScore(score, skillIds);
    skillScores.push(score);
  }

  const atTargetCount = skillScores.filter((score) => score.gap === 0).length;
  const criticalGapsCount = countSeverity(skillScores, 'CRITICAL_GAP');
  const moderateGapsCount = countSeverity(skillScores, 'MODERATE_GAP');
  const metBenchmarksCount = countSeverity(skillScores, 'BENCHMARK_MET');
  if (
    result.atTargetCount !== atTargetCount ||
    result.criticalGapsCount !== criticalGapsCount ||
    result.moderateGapsCount !== moderateGapsCount ||
    result.metBenchmarksCount !== metBenchmarksCount
  ) {
    throw contractViolation();
  }
  return {
    assessmentId: result.assessmentId,
    targetJobId: result.targetJobId,
    targetJobTitle: result.targetJobTitle,
    completedAt: result.completedAt,
    questionCount: result.questionCount,
    overallScorePercent: result.overallScorePercent,
    overallReadinessIndex: result.overallReadinessIndex,
    atTargetCount: result.atTargetCount,
    criticalGapsCount: result.criticalGapsCount,
    moderateGapsCount: result.moderateGapsCount,
    metBenchmarksCount: result.metBenchmarksCount,
    provenance,
    skillScores,
  };
}

function validateSkillScore(score: unknown, skillIds: Set<number>): asserts score is SkillScore {
  if (
    !isSkillScorePayload(score) ||
    !isPositiveInteger(score.skillId) ||
    !isNonBlankString(score.skillName) ||
    !isMasteryLevel(score.currentLevel) ||
    !isMasteryLevel(score.targetLevel) ||
    !isInteger(score.gap) ||
    !isNonBlankString(score.rationale)
  ) {
    throw contractViolation();
  }

  const expectedGap = score.currentLevel - score.targetLevel;
  const expectedSeverity: DiagnosticGapSeverity =
    expectedGap <= -2
      ? 'CRITICAL_GAP'
      : expectedGap === -1
        ? 'MODERATE_GAP'
        : 'BENCHMARK_MET';
  if (
    skillIds.has(score.skillId) ||
    score.gap !== expectedGap ||
    score.severity !== expectedSeverity
  ) {
    throw contractViolation();
  }
  skillIds.add(score.skillId);
}

function validateProvenance(provenance: unknown): asserts provenance is DiagnosticProvenance {
  if (
    !isProvenancePayload(provenance) ||
    (provenance.recommendationSource !== 'ML_MODEL' &&
      provenance.recommendationSource !== 'RULE_ENGINE') ||
    (provenance.modelStatus !== 'ONLINE' &&
      provenance.modelStatus !== 'DEGRADED' &&
      provenance.modelStatus !== 'FALLBACK') ||
    !isOptionalString(provenance.recommendationId) ||
    !isOptionalString(provenance.modelVersion) ||
    !isOptionalString(provenance.summary) ||
    !isOptionalNumberInRange(provenance.confidenceScore, 0, 1)
  ) {
    throw contractViolation();
  }
}

function countSeverity(
  scores: readonly SkillScore[],
  severity: DiagnosticGapSeverity
): number {
  return scores.filter((score) => score.severity === severity).length;
}

function contractViolation(): Error {
  return new Error('Assessment result response violated the diagnostic contract.');
}

function isAssessmentResultPayload(value: unknown): value is AssessmentResultPayload {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function isSkillScorePayload(value: unknown): value is SkillScorePayload {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function isProvenancePayload(value: unknown): value is ProvenancePayload {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function isPositiveInteger(value: unknown): value is number {
  return typeof value === 'number' && Number.isInteger(value) && value > 0;
}

function isInteger(value: unknown): value is number {
  return typeof value === 'number' && Number.isInteger(value);
}

function isNonNegativeInteger(value: unknown): value is number {
  return typeof value === 'number' && Number.isInteger(value) && value >= 0;
}

function isNumberInRange(value: unknown, minimum: number, maximum: number): value is number {
  return (
    typeof value === 'number' &&
    Number.isFinite(value) &&
    value >= minimum &&
    value <= maximum
  );
}

function isNonBlankString(value: unknown): value is string {
  return typeof value === 'string' && value.trim().length > 0;
}

function isOptionalString(value: unknown): value is string | null | undefined {
  return value === undefined || value === null || isNonBlankString(value);
}

function isOptionalNumberInRange(
  value: unknown,
  minimum: number,
  maximum: number
): value is number | null | undefined {
  return value === undefined || value === null || isNumberInRange(value, minimum, maximum);
}

function isDateTime(value: unknown): value is string {
  return isNonBlankString(value) && Number.isFinite(Date.parse(value));
}

function isMasteryLevel(value: unknown): value is SkillScore['currentLevel'] {
  return typeof value === 'number' && Number.isInteger(value) && value >= 1 && value <= 5;
}

