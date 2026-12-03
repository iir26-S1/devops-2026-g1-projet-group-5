import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { environment } from '../../../environments/environment';
import { AuthSessionService } from '../../features/auth/data-access/auth-session.service';
import { UserResponse } from '../../features/auth/data-access/auth.models';
import { AssessmentResultResponse } from '../../shared/domain/assessment-results.models';
import { JobDetail } from '../../shared/domain/framework.models';
import { LearnerDashboardResponse } from '../../shared/domain/learner-dashboard.models';
import { DashboardComponent } from './dashboard.component';

const DASHBOARD_URL = `${environment.apiUrl}/learners/me/dashboard`;

const LEARNER: UserResponse = {
  id: 42,
  email: 'candidate@engineering.org',
  fullName: 'Candidate User',
  role: 'LEARNER',
  targetJobId: 1,
};

const TARGET_PROFESSION: JobDetail = {
  id: 1,
  title: 'DevOps Engineer',
  description: 'Platform delivery and operations.',
  category: 'Platform',
  active: true,
  skills: [
    { skillId: 10, name: 'Docker', targetLevel: 4 },
    { skillId: 11, name: 'Kubernetes', targetLevel: 3 },
  ],
};

const LATEST_ASSESSMENT: AssessmentResultResponse = {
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
};

const ANALYTICS_DASHBOARD: LearnerDashboardResponse = {
  learner: LEARNER,
  onboardingState: 'ACTIVE_ANALYTICS',
  targetProfessionStatus: 'ACTIVE',
  targetProfession: TARGET_PROFESSION,
  activeSession: null,
  assessmentAnalytics: {
    completedAssessmentsCount: 2,
    latestAssessment: LATEST_ASSESSMENT,
    previousReadinessIndex: 0.3,
    readinessDelta: 0.25,
    prioritySkills: [LATEST_ASSESSMENT.skillScores[0]],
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

const ONBOARDING_DASHBOARD: LearnerDashboardResponse = {
  learner: { ...LEARNER, targetJobId: null },
  onboardingState: 'SELECT_TARGET_PROFESSION',
  targetProfessionStatus: 'NONE',
  targetProfession: null,
  activeSession: null,
  assessmentAnalytics: null,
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

describe('DashboardComponent', () => {
  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      imports: [DashboardComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    TestBed.inject(AuthSessionService).start({
      token: 'signed-token',
      tokenType: 'Bearer',
      expiresInSeconds: 3600,
      user: LEARNER,
    });
  });

  afterEach(() => {
    TestBed.inject(HttpTestingController).verify();
    sessionStorage.clear();
  });

  it('renders a loading skeleton before the dashboard resolves', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('output')?.textContent).toContain(
      'Loading learner skill analytics'
    );
    expect(compiled.querySelectorAll('p-skeleton').length).toBeGreaterThan(0);

    TestBed.inject(HttpTestingController).expectOne(DASHBOARD_URL).flush(ANALYTICS_DASHBOARD);
  });

  it('renders readiness, priority gaps, history, and pending learning path for active analytics', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();
    TestBed.inject(HttpTestingController).expectOne(DASHBOARD_URL).flush(ANALYTICS_DASHBOARD);
    fixture.detectChanges();

    const content = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(content).toContain('Candidate User');
    expect(content).toContain('DevOps Engineer');
    expect(content).toContain('READINESS IMPROVED');
    expect(content).toContain('+25 PTS VS PREVIOUS');
    expect(content).toContain('Docker');
    expect(content).toContain('PATH PENDING');
    expect(content).toContain('Learning path generation ships with US-10 and US-11.');
    expect(content).not.toContain('Choose target profession');
  });

  it('identifies the assessed profession after the learner switches targets', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();
    TestBed.inject(HttpTestingController).expectOne(DASHBOARD_URL).flush({
      ...ANALYTICS_DASHBOARD,
      learner: { ...LEARNER, targetJobId: 2 },
      targetProfession: { ...TARGET_PROFESSION, id: 2, title: 'Cloud Architect' },
    });
    fixture.detectChanges();

    const page = fixture.nativeElement as HTMLElement;
    expect(page.textContent).toContain('Your latest diagnostic measured readiness for DevOps Engineer.');
    expect(page.textContent).toContain('Run a new assessment to measure readiness for Cloud Architect.');
    expect(page.querySelector('a[href="/assessments/start"]')).not.toBeNull();
    expect(page.querySelector('a[href="/learning-path"]')).toBeNull();
  });

  it('renders the onboarding prompt when no assessment analytics exist', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();
    TestBed.inject(HttpTestingController).expectOne(DASHBOARD_URL).flush(ONBOARDING_DASHBOARD);
    fixture.detectChanges();

    const content = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(content).toContain('None selected');
    expect(content).toContain('Choose target profession');
    expect(content).not.toContain('READINESS IMPROVED');
  });

  it('shows an explicit error state and retries the dashboard request', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne(DASHBOARD_URL).flush(
      { type: 'about:blank', title: 'Service unavailable', status: 503, detail: 'Analytics engine offline.', instance: '/api/v1/learners/me/dashboard' },
      { status: 503, statusText: 'Service Unavailable' }
    );
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Analytics engine offline.');

    fixture.componentInstance.retry();
    http.expectOne(DASHBOARD_URL).flush(ANALYTICS_DASHBOARD);
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('READINESS IMPROVED');
  });

  it('surfaces a contract violation as an error state', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();
    TestBed.inject(HttpTestingController)
      .expectOne(DASHBOARD_URL)
      .flush({ ...ANALYTICS_DASHBOARD, onboardingState: 'ACTIVE_ANALYTICS', assessmentAnalytics: null });
    fixture.detectChanges();

    const content = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(content).toContain('Skill Analytics Unavailable');
    expect(content).toContain('could not be loaded');
  });
});
