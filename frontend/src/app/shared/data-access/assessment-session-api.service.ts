import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable, map } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AssessmentResultResponse } from '../domain/assessment-results.models';
import {
  ActiveAssessmentSessionResponse,
  AnswerSavedResponse,
  AssessmentAnswerSubmission,
  AssessmentQuestionItem,
  AssessmentQuestionOption,
  AssessmentSessionResponse,
} from '../domain/assessment-session.models';
import { validateAssessmentResult } from './assessment-results-api.service';

@Injectable({ providedIn: 'root' })
export class AssessmentSessionApiService {
  private readonly http = inject(HttpClient);
  private readonly base = environment.apiUrl;

  start(jobId: number): Observable<AssessmentSessionResponse> {
    return this.http
      .post<unknown>(`${this.base}/assessments/start`, { jobId })
      .pipe(map(validateAssessmentSession));
  }

  getSession(assessmentId: number): Observable<AssessmentSessionResponse> {
    return this.http
      .get<unknown>(`${this.base}/assessments/sessions/${assessmentId}`)
      .pipe(map(validateAssessmentSession));
  }

  getActiveSession(): Observable<ActiveAssessmentSessionResponse | null> {
    return this.http
      .get<unknown>(`${this.base}/assessments/sessions/active`)
      .pipe(map(validateActiveAssessmentSession));
  }

  saveAnswer(
    assessmentId: number,
    answer: AssessmentAnswerSubmission
  ): Observable<AnswerSavedResponse> {
    return this.http
      .put<unknown>(`${this.base}/assessments/sessions/${assessmentId}/answers`, answer)
      .pipe(map(validateAnswerSaved));
  }

  submit(
    assessmentId: number,
    answers: readonly AssessmentAnswerSubmission[]
  ): Observable<AssessmentResultResponse> {
    return this.http
      .post<unknown>(`${this.base}/assessments/${assessmentId}/submit`, { answers })
      .pipe(map(validateAssessmentResult));
  }
}

function validateAssessmentSession(value: unknown): AssessmentSessionResponse {
  if (
    !isRecord(value) ||
    !isPositiveInteger(value['assessmentId']) ||
    !isPositiveInteger(value['jobId']) ||
    !isNonBlankString(value['targetJobTitle']) ||
    (value['status'] !== 'IN_PROGRESS' && value['status'] !== 'COMPLETED') ||
    !isDateTime(value['startedAt']) ||
    !isPositiveInteger(value['questionBudget']) ||
    value['questionBudget'] > 24 ||
    !Array.isArray(value['questions'])
  ) {
    throw contractViolation();
  }

  const questions = value['questions'].map(validateQuestion);
  if (questions.length !== value['questionBudget']) {
    throw contractViolation();
  }

  return {
    assessmentId: value['assessmentId'],
    jobId: value['jobId'],
    targetJobTitle: value['targetJobTitle'],
    status: value['status'],
    startedAt: value['startedAt'],
    questionBudget: value['questionBudget'],
    questions,
  };
}

function validateQuestion(value: unknown): AssessmentQuestionItem {
  if (
    !isRecord(value) ||
    !isPositiveInteger(value['id']) ||
    !isPositiveInteger(value['skillId']) ||
    !isNonBlankString(value['skillName']) ||
    !isIntegerInRange(value['difficulty'], 1, 5) ||
    !isNonBlankString(value['prompt']) ||
    !Array.isArray(value['options']) ||
    value['options'].length !== 4 ||
    !Array.isArray(value['selectedOptionIds'])
  ) {
    throw contractViolation();
  }

  const options = value['options'].map(validateOption);
  const optionIds = new Set(options.map((option) => option.id));
  const selectedOptionIds = value['selectedOptionIds'];
  if (
    new Set(selectedOptionIds).size !== selectedOptionIds.length ||
    selectedOptionIds.some((id: unknown) => !isIntegerInRange(id, 0, 3) || !optionIds.has(id))
  ) {
    throw contractViolation();
  }

  return {
    id: value['id'],
    skillId: value['skillId'],
    skillName: value['skillName'],
    difficulty: value['difficulty'],
    prompt: value['prompt'],
    options,
    selectedOptionIds,
  };
}

function validateOption(value: unknown): AssessmentQuestionOption {
  if (
    !isRecord(value) ||
    !isIntegerInRange(value['id'], 0, 3) ||
    !isNonBlankString(value['text'])
  ) {
    throw contractViolation();
  }
  return { id: value['id'], text: value['text'] };
}

function validateAnswerSaved(value: unknown): AnswerSavedResponse {
  if (
    !isRecord(value) ||
    !isPositiveInteger(value['questionId']) ||
    !Array.isArray(value['selectedOptionIds']) ||
    value['selectedOptionIds'].length > 4 ||
    !isDateTime(value['savedAt'])
  ) {
    throw contractViolation();
  }

  const selectedOptionIds = value['selectedOptionIds'];
  if (
    new Set(selectedOptionIds).size !== selectedOptionIds.length ||
    selectedOptionIds.some((id: unknown) => !isIntegerInRange(id, 0, 3))
  ) {
    throw contractViolation();
  }
  return {
    questionId: value['questionId'],
    selectedOptionIds,
    savedAt: value['savedAt'],
  };
}

export function validateActiveAssessmentSession(
  value: unknown
): ActiveAssessmentSessionResponse | null {
  if (value === null) {
    return null;
  }
  if (
    !isRecord(value) ||
    !isPositiveInteger(value['assessmentId']) ||
    !isPositiveInteger(value['jobId']) ||
    !isNonBlankString(value['targetJobTitle']) ||
    !isDateTime(value['startedAt']) ||
    !isPositiveInteger(value['questionBudget']) ||
    value['questionBudget'] > 24 ||
    !isIntegerInRange(value['answeredQuestionCount'], 0, value['questionBudget'])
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

function contractViolation(): Error {
  return new Error('Assessment session response violated the assessment contract.');
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function isPositiveInteger(value: unknown): value is number {
  return typeof value === 'number' && Number.isInteger(value) && value > 0;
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
