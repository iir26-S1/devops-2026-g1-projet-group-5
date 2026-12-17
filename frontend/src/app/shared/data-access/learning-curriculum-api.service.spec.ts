import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../environments/environment';
import { LearningCurriculumApiService } from './learning-curriculum-api.service';

describe('LearningCurriculumApiService', () => {
  let service: LearningCurriculumApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(LearningCurriculumApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('generates the curriculum with the requested recommendation budget', () => {
    let completed = 0;
    service.generate(10).subscribe((curriculum) => (completed = curriculum.completedMilestones));

    const request = http.expectOne(`${environment.apiUrl}/learners/me/learning-path/curriculum`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ maxRecommendations: 10 });
    request.flush(curriculumResponse());

    expect(completed).toBe(1);
  });

  it('reads the active curriculum', () => {
    let totalMilestones = 0;
    service.getActive().subscribe((curriculum) => (totalMilestones = curriculum.totalMilestones));

    const request = http.expectOne(
      `${environment.apiUrl}/learners/me/learning-path/curriculum/active`
    );
    expect(request.request.method).toBe('GET');
    request.flush(curriculumResponse());

    expect(totalMilestones).toBe(2);
  });

  it('records milestone completion against the milestone identifier', () => {
    let progress = 0;
    service
      .setMilestoneCompletion(31, { completed: true })
      .subscribe((curriculum) => (progress = curriculum.progressPercentage));

    const request = http.expectOne(
      `${environment.apiUrl}/learners/me/learning-path/curriculum/milestones/31`
    );
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({ completed: true });

    const base = curriculumResponse();
    request.flush({
      ...base,
      completedMilestones: 2,
      progressPercentage: 100,
      milestones: [
        { ...base.milestones[0], completed: true },
        { ...base.milestones[1], completed: true, completedAt: '2026-12-16T09:03:41Z' },
      ],
    });

    expect(progress).toBe(100);
  });

  it('rejects a response whose milestone count contradicts the roadmap total', () => {
    let error: unknown;    service.getActive().subscribe({ error: (caught: unknown) => (error = caught) });

    http
      .expectOne(`${environment.apiUrl}/learners/me/learning-path/curriculum/active`)
      .flush({ ...curriculumResponse(), totalMilestones: 5 });

    expect(error).toEqual(
      jasmine.objectContaining({
        message: 'Learning curriculum response violated the learning curriculum contract.',
      })
    );
  });

  it('rejects a milestone exposing an unknown access badge', () => {
    let error: unknown;
    service.getActive().subscribe({ error: (caught: unknown) => (error = caught) });

    const payload = curriculumResponse();
    http
      .expectOne(`${environment.apiUrl}/learners/me/learning-path/curriculum/active`)
      .flush({
        ...payload,
        milestones: [{ ...payload.milestones[0], accessBadge: 'TRIAL' }, payload.milestones[1]],
      });

    expect(error).toEqual(jasmine.any(Error));
  });

  it('rejects missing or inconsistent completion timestamps', () => {
    const payload = curriculumResponse();
    const { completedAt: ignored, ...withoutTimestamp } = payload.milestones[0];
    const invalidMilestones = [
      withoutTimestamp,
      { ...payload.milestones[0], completedAt: null },
      { ...payload.milestones[1], completedAt: '2026-12-16T09:03:41Z' },
    ];

    for (const milestone of invalidMilestones) {
      let error: unknown;
      service.getActive().subscribe({ error: (caught: unknown) => (error = caught) });
      const milestones = milestone['completed']
        ? [milestone, payload.milestones[1]]
        : [payload.milestones[0], milestone];
      http.expectOne(`${environment.apiUrl}/learners/me/learning-path/curriculum/active`)
        .flush({ ...payload, milestones });
      expect(error).toEqual(jasmine.any(Error));
    }
  });
});

function curriculumResponse(
  overrides: {
    completedMilestones?: number;
    progressPercentage?: number;
    milestones?: readonly Record<string, unknown>[];
  } = {}
): {
  curriculumId: number;
  targetJobId: number;
  targetJobTitle: string;
  generatedAt: string;
  recommendationSource: string;
  modelStatus: string;
  modelVersion: string;
  completedMilestones: number;
  totalMilestones: number;
  progressPercentage: number;
  milestones: readonly Record<string, unknown>[];
} {
  return {
    curriculumId: 7,
    targetJobId: 2,
    targetJobTitle: 'DevOps Engineer',
    generatedAt: '2026-12-08T09:14:22Z',
    recommendationSource: 'ML_MODEL',
    modelStatus: 'ONLINE',
    modelVersion: 'sha256:d0aed7c64e68',
    completedMilestones: overrides.completedMilestones ?? 1,
    totalMilestones: 2,
    progressPercentage: overrides.progressPercentage ?? 50,
    milestones: overrides.milestones ?? [
      {
        milestoneId: 31,
        order: 1,
        resourceId: 4,
        title: 'Jenkins - From Zero to Hero Specialization',
        provider: 'Coursera',
        resourceUrl: 'https://www.coursera.org/specializations/jenkins',
        accessBadge: 'PAID',
        estimatedHours: 14,
        difficulty: 'BEGINNER',
        targetSkillId: 3,
        targetSkillName: 'CI/CD Pipelines',
        observedLevel: 1,
        targetLevel: 4,
        completed: true,
        completedAt: '2026-12-15T18:42:07Z',
      },
      {
        milestoneId: 32,
        order: 2,
        resourceId: 9,
        title: 'Kubernetes for Absolute Beginners',
        provider: 'Udemy',
        resourceUrl: 'https://www.udemy.com/course/kubernetes',
        accessBadge: 'FREE',
        estimatedHours: 6,
        difficulty: 'INTERMEDIATE',
        targetSkillId: 5,
        targetSkillName: 'Container Orchestration',
        observedLevel: null,
        targetLevel: 3,
        completed: false,
        completedAt: null,
      },
    ],
  };
}
