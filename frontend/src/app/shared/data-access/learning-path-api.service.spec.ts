import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { LearningPathApiService, validateLearningPath } from './learning-path-api.service';
import { environment } from '../../../environments/environment';

const ENDPOINT = `${environment.apiUrl}/learners/me/learning-path`;

function validPayload() {
  return {
    learnerId: 7,
    recommendationSource: 'ML_MODEL',
    modelStatus: 'ONLINE',
    modelVersion: 'sha256:d0aed7c64e68',
    recommendations: [
      {
        courseId: '2',
        title: 'DevOps Fundamentals',
        provider: 'Advancing Women in Tech',
        targetSkillId: 1,
        estimatedHours: 10,
        difficulty: 'BEGINNER',
        confidenceScore: 0.6471,
      },
    ],
  };
}

describe('LearningPathApiService', () => {
  let service: LearningPathApiService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(LearningPathApiService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('posts the max recommendation count and returns a validated path', () => {
    let received: unknown;
    service.requestLearningPath(3).subscribe((path) => (received = path));

    const request = httpMock.expectOne(ENDPOINT);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ maxRecommendations: 3 });
    request.flush(validPayload());

    expect(received).toEqual(validPayload() as never);
  });

  it('propagates a 503 instead of substituting a result', () => {
    let status: number | undefined;
    service.requestLearningPath(3).subscribe({
      error: (error) => (status = error.status),
    });

    httpMock.expectOne(ENDPOINT).flush(
      { status: 503, title: 'Service Unavailable', detail: 'unavailable' },
      { status: 503, statusText: 'Service Unavailable' }
    );

    expect(status).toBe(503);
  });

  it('recognises only 503 as unavailable', () => {
    expect(
      LearningPathApiService.isUnavailable(
        new (class extends Error {
          status = 503;
        })() as unknown
      )
    ).toBe(false);
  });

  it('rejects a payload that claims an unknown model status', () => {
    expect(() => validateLearningPath({ ...validPayload(), modelStatus: 'DEGRADED' })).toThrow();
  });

  it('rejects a RULE_ENGINE source because US-09 forbids substituted recommendations', () => {
    expect(() =>
      validateLearningPath({ ...validPayload(), recommendationSource: 'RULE_ENGINE' })
    ).toThrow();
  });

  it('rejects a payload without provenance', () => {
    const payload: Record<string, unknown> = validPayload();
    delete payload['recommendationSource'];
    expect(() => validateLearningPath(payload)).toThrow();
  });

  it('rejects a course with an out-of-range confidence score', () => {
    const payload = validPayload();
    const broken = {
      ...payload,
      recommendations: [{ ...payload.recommendations[0], confidenceScore: 1.5 }],
    };
    expect(() => validateLearningPath(broken)).toThrow();
  });
});
