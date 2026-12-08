import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { environment } from '../../../environments/environment';
import { LearningPathResponse, RecommendedCourse } from '../domain/learning-path.models';

@Injectable({ providedIn: 'root' })
export class LearningPathApiService {
  private readonly http = inject(HttpClient);
  private readonly base = environment.apiUrl;

  /**
   * Requests a fresh learning path. Errors, including a 503, propagate unchanged: the caller must
   * never receive a substituted or empty path that could be mistaken for a real recommendation.
   */
  requestLearningPath(maxRecommendations: number): Observable<LearningPathResponse> {
    return this.http
      .post<unknown>(`${this.base}/learners/me/learning-path`, { maxRecommendations })
      .pipe(map((result) => validateLearningPath(result)));
  }

  static isUnavailable(error: unknown): error is HttpErrorResponse {
    return error instanceof HttpErrorResponse && error.status === 503;
  }
}

export function validateLearningPath(result: unknown): LearningPathResponse {
  const payload = asObject(result);
  const learnerId = payload['learnerId'];
  const source = payload['recommendationSource'];
  const modelStatus = payload['modelStatus'];
  const modelVersion = payload['modelVersion'];
  const rawRecommendations = payload['recommendations'];

  if (
    !isPositiveInteger(learnerId) ||
    source !== 'ML_MODEL' ||
    modelStatus !== 'ONLINE' ||
    !isNonBlankString(modelVersion) ||
    !Array.isArray(rawRecommendations)
  ) {
    throw contractViolation();
  }

  const recommendations: RecommendedCourse[] = [];
  for (const course of rawRecommendations) {
    recommendations.push(toCourse(course));
  }

  return {
    learnerId,
    recommendationSource: source,
    modelStatus,
    modelVersion,
    recommendations,
  };
}

function toCourse(value: unknown): RecommendedCourse {
  const course = asObject(value);
  const courseId = course['courseId'];
  const title = course['title'];
  const provider = course['provider'];
  const targetSkillId = course['targetSkillId'];
  const estimatedHours = course['estimatedHours'];
  const difficulty = course['difficulty'];
  const confidenceScore = course['confidenceScore'];

  if (
    !isNonBlankString(courseId) ||
    !isNonBlankString(title) ||
    !isNonBlankString(provider) ||
    !isNonNegativeInteger(targetSkillId) ||
    !isNonNegativeInteger(estimatedHours) ||
    !isNonBlankString(difficulty) ||
    !isNumberInRange(confidenceScore, 0, 1)
  ) {
    throw contractViolation();
  }

  return { courseId, title, provider, targetSkillId, estimatedHours, difficulty, confidenceScore };
}

function asObject(value: unknown): Readonly<Record<string, unknown>> {
  if (typeof value !== 'object' || value === null || Array.isArray(value)) {
    throw contractViolation();
  }
  return value as Readonly<Record<string, unknown>>;
}

function contractViolation(): Error {
  return new Error('Learning path response violated the recommendation contract.');
}

function isNonBlankString(value: unknown): value is string {
  return typeof value === 'string' && value.trim().length > 0;
}

function isPositiveInteger(value: unknown): value is number {
  return typeof value === 'number' && Number.isInteger(value) && value > 0;
}

function isNonNegativeInteger(value: unknown): value is number {
  return typeof value === 'number' && Number.isInteger(value) && value >= 0;
}

function isNumberInRange(value: unknown, minimum: number, maximum: number): value is number {
  return typeof value === 'number' && Number.isFinite(value) && value >= minimum && value <= maximum;
}
