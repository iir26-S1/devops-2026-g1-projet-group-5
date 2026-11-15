import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { RecommendationApiService } from './recommendation-api.service';
import { environment } from '../../../environments/environment';
import { LearningPathResponse, RecommendationRequest } from '../domain/recommendation.models';

describe('RecommendationApiService', () => {
  let api: RecommendationApiService;
  let http: HttpTestingController;

  const response: LearningPathResponse = {
    targetJobId: 1,
    recommendationSource: 'ML_MODEL',
    modelStatus: 'ONLINE',
    modelVersion: 'content-tfidf-1.1.0',
    confidenceScore: 0.8875,
    generatedAt: '2026-11-15T10:00:00Z',
    overallReadinessIndex: 0.55,
    gaps: [
      {
        skillId: 10,
        skillName: 'Kubernetes',
        currentLevel: 1,
        targetLevel: 4,
        deficit: 3,
        severity: 'CRITICAL',
      },
    ],
    recommendations: [
      {
        resourceId: 2,
        title: 'Kubernetes Basics',
        provider: 'CNCF',
        url: 'https://kubernetes.io/docs/tutorials/kubernetes-basics/',
        resourceType: 'DOCUMENTATION',
        difficulty: 'BEGINNER',
        language: 'en',
        accessType: 'FREE',
        targetSkillId: 10,
        targetSkillName: 'Kubernetes',
        estimatedHours: 4,
        gapSeverity: 'CRITICAL',
        relevanceScore: 1,
        confidenceScore: 1,
        justification: 'Targets Kubernetes',
      },
    ],
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(RecommendationApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
  });

  it('should post assessments and return the provenance payload', () => {
    const request: RecommendationRequest = {
      skillAssessments: [{ skillId: 10, currentLevel: 1 }],
      maxRecommendations: 5,
    };
    let received: LearningPathResponse | undefined;

    api.recommend(request).subscribe((value) => {
      received = value;
    });

    const httpRequest = http.expectOne(`${environment.apiUrl}/recommendations`);
    expect(httpRequest.request.method).toBe('POST');
    expect(httpRequest.request.body).toEqual(request);

    httpRequest.flush(response);

    expect(received?.recommendationSource).toBe('ML_MODEL');
    expect(received?.modelVersion).toBe('content-tfidf-1.1.0');
    expect(received?.recommendations[0].confidenceScore).toBe(1);
  });
});