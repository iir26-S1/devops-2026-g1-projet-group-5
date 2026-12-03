import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../environments/environment';
import { LearnerDashboardResponse } from '../domain/learner-dashboard.models';
import { LearnerDashboardApiService, validateLearnerDashboard } from './learner-dashboard-api.service';

const DASHBOARD_URL = `${environment.apiUrl}/learners/me/dashboard`;

function buildDashboard(): LearnerDashboardResponse {
  return {
    learner: {
      id: 42,
      email: 'candidate@engineering.org',
      fullName: 'Candidate User',
      role: 'LEARNER',
      targetJobId: 1,
    },
    onboardingState: 'ACTIVE_ANALYTICS',
    targetProfessionStatus: 'ACTIVE',
    targetProfession: {
      id: 1,
      title: 'DevOps Engineer',
      description: 'Platform delivery and operations.',
      category: 'Platform',
      active: true,
      skills: [
        { skillId: 10, name: 'Docker', targetLevel: 4 },
        { skillId: 11, name: 'Kubernetes', targetLevel: 3 },
      ],
    },
    activeSession: null,
    assessmentAnalytics: {
      completedAssessmentsCount: 2,
      latestAssessment: {
        assessmentId: 501,
        targetJobId: 1,
        targetJobTitle: 'DevOps Engineer',
        completedAt: '2026-12-01T10:00:00Z',
        questionCount: 12,
        overallScorePercent: 62.5,
        overallReadinessIndex: 0.55,
        atTargetCount: 1,
        criticalGapsCount: 1,
        moderateGapsCount: 0,
        metBenchmarksCount: 1,
        skillScores: [
          {
            skillId: 10,
            skillName: 'Docker',
            currentLevel: 2,
            targetLevel: 4,
            gap: -2,
            severity: 'CRITICAL_GAP',
            rationale: 'Container packaging not demonstrated.',
          },
          {
            skillId: 11,
            skillName: 'Kubernetes',
            currentLevel: 3,
            targetLevel: 3,
            gap: 0,
            severity: 'BENCHMARK_MET',
            rationale: 'Baseline orchestration knowledge confirmed.',
          },
        ],
      },
      previousReadinessIndex: 0.3,
      readinessDelta: 0.25,
      prioritySkills: [
        {
          skillId: 10,
          skillName: 'Docker',
          currentLevel: 2,
          targetLevel: 4,
          gap: -2,
          severity: 'CRITICAL_GAP',
          rationale: 'Container packaging not demonstrated.',
        },
      ],
      recentAssessments: [
        {
          assessmentId: 501,
          targetJobId: 1,
          targetJobTitle: 'DevOps Engineer',
          completedAt: '2026-12-01T10:00:00Z',
          questionCount: 12,
          overallScorePercent: 62.5,
          overallReadinessIndex: 0.55,
          criticalGapsCount: 1,
          moderateGapsCount: 0,
          metBenchmarksCount: 1,
        },
      ],
    },
    learningPath: {
      availability: 'UNAVAILABLE',
      statusDetail: 'Learning path generation ships with US-10 and US-11.',
      completionPercent: null,
      completedModulesCount: 0,
      totalModulesCount: 0,
      activeModules: [],
      nextMilestones: [],
    },
  };
}

describe('LearnerDashboardApiService', () => {
  let service: LearnerDashboardApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(LearnerDashboardApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
  });

  it('requests the learner dashboard endpoint and returns the validated payload', () => {
    let received: LearnerDashboardResponse | undefined;
    service.getDashboard().subscribe((dashboard) => {
      received = dashboard;
    });

    http.expectOne(DASHBOARD_URL).flush(buildDashboard());

    expect(received?.onboardingState).toBe('ACTIVE_ANALYTICS');
    expect(received?.assessmentAnalytics?.prioritySkills.length).toBe(1);
  });

  it('propagates a contract violation when the payload is not an object', () => {
    let error: unknown;
    service.getDashboard().subscribe({ error: (value: unknown) => (error = value) });

    http.expectOne(DASHBOARD_URL).flush([]);

    expect((error as Error).message).toContain('violated the analytics contract');
  });
});

describe('validateLearnerDashboard', () => {
  it('accepts a consistent active analytics payload', () => {
    expect(() => validateLearnerDashboard(buildDashboard())).not.toThrow();
  });

  it('rejects an active analytics state without analytics', () => {
    const payload = { ...buildDashboard(), assessmentAnalytics: null };
    expect(() => validateLearnerDashboard(payload)).toThrowError(
      /violated the analytics contract/
    );
  });

  it('rejects an active target profession without a profession payload', () => {
    const payload = { ...buildDashboard(), targetProfession: null };
    expect(() => validateLearnerDashboard(payload)).toThrowError(
      /violated the analytics contract/
    );
  });

  it('rejects a resume state without an active session', () => {
    const payload = { ...buildDashboard(), onboardingState: 'RESUME_FIRST_ASSESSMENT' };
    expect(() => validateLearnerDashboard(payload)).toThrowError(
      /violated the analytics contract/
    );
  });

  it('rejects a readiness delta that does not match the readiness indexes', () => {
    const base = buildDashboard();
    const payload = {
      ...base,
      assessmentAnalytics: { ...base.assessmentAnalytics, readinessDelta: 0.5 },
    };
    expect(() => validateLearnerDashboard(payload)).toThrowError(
      /violated the analytics contract/
    );
  });

  it('rejects a previous readiness index without a delta', () => {
    const base = buildDashboard();
    const payload = {
      ...base,
      assessmentAnalytics: { ...base.assessmentAnalytics, readinessDelta: null },
    };
    expect(() => validateLearnerDashboard(payload)).toThrowError(
      /violated the analytics contract/
    );
  });

  it('rejects priority skills that are not gaps in the latest assessment', () => {
    const base = buildDashboard();
    const payload = {
      ...base,
      assessmentAnalytics: {
        ...base.assessmentAnalytics,
        prioritySkills: [base.assessmentAnalytics?.latestAssessment.skillScores[1]],
      },
    };
    expect(() => validateLearnerDashboard(payload)).toThrowError(
      /violated the analytics contract/
    );
  });

  it('rejects more recent assessments than completed assessments', () => {
    const base = buildDashboard();
    const payload = {
      ...base,
      assessmentAnalytics: { ...base.assessmentAnalytics, completedAssessmentsCount: 0 },
    };
    expect(() => validateLearnerDashboard(payload)).toThrowError(
      /violated the analytics contract/
    );
  });

  it('rejects an unavailable learning path that exposes active modules', () => {
    const base = buildDashboard();
    const payload = {
      ...base,
      learningPath: {
        ...base.learningPath,
        activeModules: [
          {
            moduleId: 'module-1',
            title: 'Container fundamentals',
            skillId: 10,
            skillName: 'Docker',
            provider: 'Internal',
            difficulty: 'BEGINNER',
            completed: false,
          },
        ],
      },
    };
    expect(() => validateLearnerDashboard(payload)).toThrowError(
      /violated the analytics contract/
    );
  });

  it('rejects milestones whose completed resources exceed the total', () => {
    const base = buildDashboard();
    const payload = {
      ...base,
      learningPath: {
        ...base.learningPath,
        nextMilestones: [
          {
            competencyId: 10,
            competencyName: 'Docker',
            targetLevel: 4,
            observedLevel: 2,
            completedResourcesCount: 3,
            totalResourcesCount: 2,
          },
        ],
      },
    };
    expect(() => validateLearnerDashboard(payload)).toThrowError(
      /violated the analytics contract/
    );
  });

  it('rejects an unknown onboarding state', () => {
    const payload = { ...buildDashboard(), onboardingState: 'UNKNOWN_STATE' };
    expect(() => validateLearnerDashboard(payload)).toThrowError(/onboardingState/);
  });
});
