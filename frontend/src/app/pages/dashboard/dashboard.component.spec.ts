import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { environment } from '../../../environments/environment';
import { AuthSessionService } from '../../features/auth/data-access/auth-session.service';
import { LearnerDashboardResponse } from '../../shared/domain/learner-dashboard.models';
import { ANALYTICS_DASHBOARD, LEARNER, TARGET_PROFESSION } from '../../shared/data-access/learner-dashboard.fixture';
import { DashboardComponent } from './dashboard.component';

const DASHBOARD_URL = `${environment.apiUrl}/learners/me/dashboard`;

const ONBOARDING_DASHBOARD: LearnerDashboardResponse = {
  learner: { ...LEARNER, targetJobId: null },
  onboardingState: 'SELECT_TARGET_PROFESSION',
  targetProfessionStatus: 'NONE',
  targetProfession: null,
  activeSession: null,
  assessmentAnalytics: null,
  learningPath: ANALYTICS_DASHBOARD.learningPath,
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
    expect(content).toContain('2 completed');
    expect((fixture.nativeElement as HTMLElement).querySelector('table a')?.getAttribute('href'))
      .toBe('/assessments/501/results');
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

  it('links to the same active session during onboarding and after a completed report', () => {
    const activeSession = {
      assessmentId: 77, jobId: 1, targetJobTitle: 'DevOps Engineer',
      startedAt: '2026-12-01T10:00:00Z', questionBudget: 12, answeredQuestionCount: 5,
    };
    const http = TestBed.inject(HttpTestingController);
    for (const dashboard of [
      { ...ANALYTICS_DASHBOARD, activeSession },
      { ...ANALYTICS_DASHBOARD, activeSession, assessmentAnalytics: null, onboardingState: 'RESUME_FIRST_ASSESSMENT' },
    ]) {
      const fixture = TestBed.createComponent(DashboardComponent);
      fixture.detectChanges();
      http.expectOne(DASHBOARD_URL).flush(dashboard);
      fixture.detectChanges();

      const view = fixture.nativeElement as HTMLElement;
      expect(view.querySelector('a[href="/assessments/sessions/77"]')?.textContent).toContain('Resume');
      expect(view.querySelector('a[href="/assessments/start"]')).toBeNull();
      fixture.destroy();
    }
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
