import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { environment } from '../../../environments/environment';
import {
  AssessmentResultResponse,
  DiagnosticGapSeverity,
  SkillScore,
} from '../domain/assessment-results.models';

@Injectable({ providedIn: 'root' })
export class AssessmentResultsApiService {
  private readonly http = inject(HttpClient);
  private readonly base = environment.apiUrl;

  getResults(assessmentId: number): Observable<AssessmentResultResponse> {
    return this.http
      .get<AssessmentResultResponse>(`${this.base}/assessments/${assessmentId}/results`)
      .pipe(map((result) => validateAssessmentResult(result)));
  }
}

function validateAssessmentResult(result: AssessmentResultResponse): AssessmentResultResponse {
  if (
    !Number.isInteger(result.assessmentId) ||
    result.assessmentId <= 0 ||
    !Number.isInteger(result.targetJobId) ||
    result.targetJobId <= 0 ||
    !Number.isInteger(result.questionCount) ||
    result.questionCount <= 0 ||
    result.overallScorePercent < 0 ||
    result.overallScorePercent > 100 ||
    result.overallReadinessIndex < 0 ||
    result.overallReadinessIndex > 1
  ) {
    throw contractViolation();
  }

  const skillIds = new Set<number>();
  for (const score of result.skillScores) {
    validateSkillScore(score, skillIds);
  }

  const atTargetCount = result.skillScores.filter((score) => score.gap === 0).length;
  const criticalGapsCount = countSeverity(result.skillScores, 'CRITICAL_GAP');
  const moderateGapsCount = countSeverity(result.skillScores, 'MODERATE_GAP');
  const metBenchmarksCount = countSeverity(result.skillScores, 'BENCHMARK_MET');
  if (
    result.atTargetCount !== atTargetCount ||
    result.criticalGapsCount !== criticalGapsCount ||
    result.moderateGapsCount !== moderateGapsCount ||
    result.metBenchmarksCount !== metBenchmarksCount
  ) {
    throw contractViolation();
  }
  return result;
}

function validateSkillScore(score: SkillScore, skillIds: Set<number>): void {
  const expectedGap = score.currentLevel - score.targetLevel;
  const expectedSeverity: DiagnosticGapSeverity =
    expectedGap <= -2
      ? 'CRITICAL_GAP'
      : expectedGap === -1
        ? 'MODERATE_GAP'
        : 'BENCHMARK_MET';
  if (
    !Number.isInteger(score.skillId) ||
    score.skillId <= 0 ||
    skillIds.has(score.skillId) ||
    !Number.isInteger(score.currentLevel) ||
    score.currentLevel < 1 ||
    score.currentLevel > 5 ||
    !Number.isInteger(score.targetLevel) ||
    score.targetLevel < 1 ||
    score.targetLevel > 5 ||
    score.gap !== expectedGap ||
    score.severity !== expectedSeverity ||
    score.rationale.trim().length === 0
  ) {
    throw contractViolation();
  }
  skillIds.add(score.skillId);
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

