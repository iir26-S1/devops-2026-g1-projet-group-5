import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../environments/environment';
import { AssessmentResultResponse } from '../domain/assessment-results.models';
import { AssessmentResultsApiService } from './assessment-results-api.service';

describe('AssessmentResultsApiService', () => {
  let api: AssessmentResultsApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(AssessmentResultsApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
  });

  it('fetches diagnostic results for an assessment session', () => {
    let response: AssessmentResultResponse | undefined;
    const payload: AssessmentResultResponse = {
      assessmentId: 1104,
      targetJobId: 4,
      targetJobTitle: 'Cloud Platform Engineer',
      completedAt: '2026-11-04T14:32:00Z',
      questionCount: 18,
      overallScorePercent: 68,
      overallReadinessIndex: 0.62,
      atTargetCount: 0,
      criticalGapsCount: 1,
      moderateGapsCount: 0,
      metBenchmarksCount: 0,
      provenance: {
        recommendationId: 'R-593',
        recommendationSource: 'ML_MODEL',
        modelStatus: 'ONLINE',
        modelVersion: 'recommender-onnx-1.1.0',
        confidenceScore: 0.86,
        summary: 'Ranks gaps by role criticality, delta magnitude, and validated prerequisite order.',
      },
      skillScores: [
        {
          skillId: 1,
          skillName: 'Container orchestration',
          currentLevel: 2,
          targetLevel: 4,
          gap: -2,
          severity: 'CRITICAL_GAP',
          rationale: 'Routine workload actions were correct; eviction lifecycles need reinforcement.',
        },
      ],
    };

    api.getResults(1104).subscribe((res) => (response = res));

    const req = http.expectOne(`${environment.apiUrl}/assessments/1104/results`);
    expect(req.request.method).toBe('GET');
    req.flush(payload);

    expect(response?.assessmentId).toBe(1104);
    expect(response?.provenance?.recommendationSource).toBe('ML_MODEL');
    expect(response?.skillScores.length).toBe(1);
  });

  it('rejects a response whose signed gap contradicts its levels', () => {
    let failure: unknown;
    api.getResults(1104).subscribe({ error: (error: unknown) => (failure = error) });

    const req = http.expectOne(`${environment.apiUrl}/assessments/1104/results`);
    req.flush({
      assessmentId: 1104,
      targetJobId: 4,
      targetJobTitle: 'Cloud Platform Engineer',
      completedAt: '2026-11-04T14:32:00Z',
      questionCount: 2,
      overallScorePercent: 50,
      overallReadinessIndex: 0.5,
      atTargetCount: 0,
      criticalGapsCount: 1,
      moderateGapsCount: 0,
      metBenchmarksCount: 0,
      skillScores: [
        {
          skillId: 1,
          skillName: 'Container orchestration',
          currentLevel: 2,
          targetLevel: 4,
          gap: -1,
          severity: 'CRITICAL_GAP',
          rationale: 'Eviction lifecycle evidence was incomplete.',
        },
      ],
    });

    expect(failure).toEqual(
      jasmine.objectContaining({
        message: 'Assessment result response violated the diagnostic contract.',
      })
    );
  });

  it('rejects fractional mastery levels', () => {
    let failure: unknown;
    api.getResults(1104).subscribe({ error: (error: unknown) => (failure = error) });

    const req = http.expectOne(`${environment.apiUrl}/assessments/1104/results`);
    req.flush({
      assessmentId: 1104,
      targetJobId: 4,
      targetJobTitle: 'Cloud Platform Engineer',
      completedAt: '2026-11-04T14:32:00Z',
      questionCount: 2,
      overallScorePercent: 50,
      overallReadinessIndex: 0.5,
      atTargetCount: 0,
      criticalGapsCount: 1,
      moderateGapsCount: 0,
      metBenchmarksCount: 0,
      skillScores: [
        {
          skillId: 1,
          skillName: 'Container orchestration',
          currentLevel: 2.5,
          targetLevel: 4,
          gap: -1.5,
          severity: 'CRITICAL_GAP',
          rationale: 'Eviction lifecycle evidence was incomplete.',
        },
      ],
    });

    expect(failure).toEqual(
      jasmine.objectContaining({
        message: 'Assessment result response violated the diagnostic contract.',
      })
    );
  });

  it('rejects non-finite aggregate metrics', () => {
    let failure: unknown;
    api.getResults(1104).subscribe({ error: (error: unknown) => (failure = error) });

    const req = http.expectOne(`${environment.apiUrl}/assessments/1104/results`);
    req.flush({ ...validPayload(), overallReadinessIndex: Number.NaN });

    expect(failure).toEqual(
      jasmine.objectContaining({
        message: 'Assessment result response violated the diagnostic contract.',
      })
    );
  });

  it('rejects missing required response fields', () => {
    let failure: unknown;
    api.getResults(1104).subscribe({ error: (error: unknown) => (failure = error) });

    const req = http.expectOne(`${environment.apiUrl}/assessments/1104/results`);
    req.flush({ ...validPayload(), targetJobTitle: null, skillScores: null });

    expect(failure).toEqual(
      jasmine.objectContaining({
        message: 'Assessment result response violated the diagnostic contract.',
      })
    );
  });

  it('rejects malformed competency string fields', () => {
    let failure: unknown;
    api.getResults(1104).subscribe({ error: (error: unknown) => (failure = error) });
    const payload = validPayload();

    const req = http.expectOne(`${environment.apiUrl}/assessments/1104/results`);
    req.flush({
      ...payload,
      skillScores: [{ ...payload.skillScores[0], skillName: 42 }],
    });

    expect(failure).toEqual(
      jasmine.objectContaining({
        message: 'Assessment result response violated the diagnostic contract.',
      })
    );
  });
});

function validPayload(): AssessmentResultResponse {
  return {
    assessmentId: 1104,
    targetJobId: 4,
    targetJobTitle: 'Cloud Platform Engineer',
    completedAt: '2026-11-04T14:32:00Z',
    questionCount: 2,
    overallScorePercent: 50,
    overallReadinessIndex: 0.5,
    atTargetCount: 0,
    criticalGapsCount: 1,
    moderateGapsCount: 0,
    metBenchmarksCount: 0,
    skillScores: [
      {
        skillId: 1,
        skillName: 'Container orchestration',
        currentLevel: 2,
        targetLevel: 4,
        gap: -2,
        severity: 'CRITICAL_GAP',
        rationale: 'Eviction lifecycle evidence was incomplete.',
      },
    ],
  };
}

