import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../environments/environment';
import { LearnerDashboardResponse } from '../domain/learner-dashboard.models';
import { ANALYTICS_DASHBOARD } from './learner-dashboard.fixture';
import { LearnerDashboardApiService, validateLearnerDashboard } from './learner-dashboard-api.service';

const DASHBOARD_URL = `${environment.apiUrl}/learners/me/dashboard`;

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

    http.expectOne(DASHBOARD_URL).flush(ANALYTICS_DASHBOARD);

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
    expect(() => validateLearnerDashboard(ANALYTICS_DASHBOARD)).not.toThrow();
  });

  it('rejects an active analytics state without analytics', () => {
    const payload = { ...ANALYTICS_DASHBOARD, assessmentAnalytics: null };
    expect(() => validateLearnerDashboard(payload)).toThrowError(
      /violated the analytics contract/
    );
  });

  it('rejects an active target profession without a profession payload', () => {
    const payload = { ...ANALYTICS_DASHBOARD, targetProfession: null };
    expect(() => validateLearnerDashboard(payload)).toThrowError(
      /violated the analytics contract/
    );
  });

  it('rejects a resume state without an active session', () => {
    const payload = { ...ANALYTICS_DASHBOARD, onboardingState: 'RESUME_FIRST_ASSESSMENT' };
    expect(() => validateLearnerDashboard(payload)).toThrowError(
      /violated the analytics contract/
    );
  });

  it('rejects a readiness delta that does not match the readiness indexes', () => {
    const base = ANALYTICS_DASHBOARD;
    const payload = {
      ...base,
      assessmentAnalytics: { ...base.assessmentAnalytics, readinessDelta: 0.5 },
    };
    expect(() => validateLearnerDashboard(payload)).toThrowError(
      /violated the analytics contract/
    );
  });

  it('rejects a previous readiness index without a delta', () => {
    const base = ANALYTICS_DASHBOARD;
    const payload = {
      ...base,
      assessmentAnalytics: { ...base.assessmentAnalytics, readinessDelta: null },
    };
    expect(() => validateLearnerDashboard(payload)).toThrowError(
      /violated the analytics contract/
    );
  });

  it('rejects priority skills that are not gaps in the latest assessment', () => {
    const base = ANALYTICS_DASHBOARD;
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
    const base = ANALYTICS_DASHBOARD;
    const payload = {
      ...base,
      assessmentAnalytics: { ...base.assessmentAnalytics, completedAssessmentsCount: 0 },
    };
    expect(() => validateLearnerDashboard(payload)).toThrowError(
      /violated the analytics contract/
    );
  });

  it('rejects an unavailable learning path that exposes active modules', () => {
    const base = ANALYTICS_DASHBOARD;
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
    const base = ANALYTICS_DASHBOARD;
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
    const payload = { ...ANALYTICS_DASHBOARD, onboardingState: 'UNKNOWN_STATE' };
    expect(() => validateLearnerDashboard(payload)).toThrowError(/onboardingState/);
  });
});
