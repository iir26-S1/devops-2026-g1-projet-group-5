import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { environment } from '../../../environments/environment';
import { AuthSessionService } from '../../features/auth/data-access/auth-session.service';
import { DashboardComponent } from './dashboard.component';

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
      user: {
        id: 42,
        email: 'candidate@engineering.org',
        fullName: 'Candidate User',
        role: 'LEARNER',
        targetJobId: null,
      },
    });
  });

  afterEach(() => {
    TestBed.inject(HttpTestingController).verify();
    sessionStorage.clear();
  });

  it('loads and renders the user profile with empty target profession state', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne(`${environment.apiUrl}/learners/me/learning-path/curriculum/active`).flush(null, { status: 404, statusText: 'Not Found' });
    flushNoActiveSession(http);
    const request = http.expectOne(`${environment.apiUrl}/users/me`);
    request.flush({
      id: 42,
      email: 'candidate@engineering.org',
      fullName: 'Candidate User',
      role: 'LEARNER',
      targetJobId: null,
    });
    fixture.detectChanges();

    const content = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(content).toContain('Welcome back, Candidate User.');
    expect(content).toContain('candidate@engineering.org');
    expect(content).toContain('No Target Profession Selected');
    expect(content).toContain('Choose target profession');
  });

  it('loads and displays active target profession when targetJobId exists', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne(`${environment.apiUrl}/learners/me/learning-path/curriculum/active`).flush(null, { status: 404, statusText: 'Not Found' });
    flushNoActiveSession(http);

    http.expectOne(`${environment.apiUrl}/users/me`).flush({
      id: 42,
      email: 'candidate@engineering.org',
      fullName: 'Candidate User',
      role: 'LEARNER',
      targetJobId: 1,
    });

    http.expectOne(`${environment.apiUrl}/jobs/1`).flush({
      id: 1,
      title: 'DevOps Engineer',
      description: 'Platform delivery and operations.',
      category: 'Platform',
      active: true,
      skills: [
        { skillId: 10, name: 'Docker', targetLevel: 4 },
        { skillId: 11, name: 'Kubernetes', targetLevel: 3 },
      ],
    });
    fixture.detectChanges();

    const content = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(content).toContain('DevOps Engineer');
    expect(content).toContain('Platform delivery and operations.');
    expect(content).toContain('2 Competencies');
    expect(content).toContain('View competency expectations');
    expect(content).toContain('Change target profession');
    const dashboard = fixture.nativeElement as HTMLElement;
    expect(dashboard.querySelector('a[href="/jobs/1"]')).not.toBeNull();
    expect(dashboard.querySelector('a[href="/jobs"]')).not.toBeNull();
    expect(dashboard.querySelector('a[href="/assessments/start"]')).not.toBeNull();
    expect(content).toContain('Start first assessment');
  });

  it('displays archived state when selected profession returns 404', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne(`${environment.apiUrl}/learners/me/learning-path/curriculum/active`).flush(null, { status: 404, statusText: 'Not Found' });
    flushNoActiveSession(http);

    http.expectOne(`${environment.apiUrl}/users/me`).flush({
      id: 42,
      email: 'candidate@engineering.org',
      fullName: 'Candidate User',
      role: 'LEARNER',
      targetJobId: 99,
    });

    http.expectOne(`${environment.apiUrl}/jobs/99`).flush(
      { title: 'Not Found' },
      { status: 404, statusText: 'Not Found' }
    );
    fixture.detectChanges();

    const content = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(content).toContain('Selected Target Profession Unavailable');
    expect(content).toContain('Choose active profession');
  });

  it('displays target loading failure when target job API encounters server error', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne(`${environment.apiUrl}/learners/me/learning-path/curriculum/active`).flush(null, { status: 404, statusText: 'Not Found' });
    flushNoActiveSession(http);

    http.expectOne(`${environment.apiUrl}/users/me`).flush({
      id: 42,
      email: 'candidate@engineering.org',
      fullName: 'Candidate User',
      role: 'LEARNER',
      targetJobId: 1,
    });

    http.expectOne(`${environment.apiUrl}/jobs/1`).flush(
      { title: 'Server Error' },
      { status: 500, statusText: 'Internal Server Error' }
    );
    fixture.detectChanges();

    const content = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(content).toContain('Target Profession Unavailable');
  });

  it('shows an explicit error state and retries the profile request', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne(`${environment.apiUrl}/learners/me/learning-path/curriculum/active`).flush(null, { status: 404, statusText: 'Not Found' });
    flushNoActiveSession(http);
    http.expectOne(`${environment.apiUrl}/users/me`).flush(
      { title: 'Service unavailable' },
      { status: 503, statusText: 'Service Unavailable' }
    );
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Profile Unavailable');

    fixture.componentInstance.retry();
    http.expectOne(`${environment.apiUrl}/users/me`).flush({
      id: 42,
      email: 'candidate@engineering.org',
      fullName: 'Candidate User',
      role: 'LEARNER',
      targetJobId: null,
    });
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain(
      'Welcome back, Candidate User.'
    );
  });

  it('offers resume for an active assessment when no target profession is selected', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne(`${environment.apiUrl}/learners/me/learning-path/curriculum/active`).flush(null, { status: 404, statusText: 'Not Found' });
    http.expectOne(`${environment.apiUrl}/assessments/history`).flush([]);

    http.expectOne(`${environment.apiUrl}/assessments/sessions/active`).flush({
      assessmentId: 77,
      jobId: 8,
      targetJobTitle: 'DevOps Engineer',
      startedAt: '2026-12-01T10:00:00Z',
      questionBudget: 12,
      answeredQuestionCount: 5,
    });
    http.expectOne(`${environment.apiUrl}/users/me`).flush({
      id: 42,
      email: 'candidate@engineering.org',
      fullName: 'Candidate User',
      role: 'LEARNER',
      targetJobId: null,
    });
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Assessment in progress');
    expect(compiled.textContent).toContain('5 of 12 questions answered');
    expect(compiled.querySelector('a[href="/assessments/sessions/77"]')).not.toBeNull();
  });

  it('shows readiness for the assessed profession when the current target has changed', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne(`${environment.apiUrl}/learners/me/learning-path/curriculum/active`).flush(null, { status: 404, statusText: 'Not Found' });
    http.expectOne(`${environment.apiUrl}/assessments/history`).flush([{
      assessmentId: 12,
      targetJobId: 1,
      targetJobTitle: 'DevOps Engineer',
      completedAt: '2026-12-01T10:00:00Z',
      questionCount: 8,
      overallScorePercent: 100,
      overallReadinessIndex: 1,
      atTargetCount: 1,
      criticalGapsCount: 1,
      moderateGapsCount: 1,
      metBenchmarksCount: 1,
      skillScores: [
        { skillId: 1, skillName: 'Docker', currentLevel: 3, targetLevel: 4, gap: -1,
          severity: 'MODERATE_GAP', rationale: 'Review container networking.' },
        { skillId: 2, skillName: 'Kubernetes', currentLevel: 2, targetLevel: 4, gap: -2,
          severity: 'CRITICAL_GAP', rationale: 'Review orchestration.' },
        { skillId: 3, skillName: 'Linux', currentLevel: 3, targetLevel: 3, gap: 0,
          severity: 'BENCHMARK_MET', rationale: 'Target met.' },
      ],
    }]);
    http.expectOne(`${environment.apiUrl}/assessments/sessions/active`).flush(null);
    http.expectOne(`${environment.apiUrl}/users/me`).flush({
      id: 42, email: 'candidate@engineering.org', fullName: 'Candidate User',
      role: 'LEARNER', targetJobId: 2,
    });
    http.expectOne(`${environment.apiUrl}/jobs/2`).flush({
      id: 2, title: 'Platform Engineer', category: 'Platform', skills: [], active: true,
    });
    fixture.detectChanges();
    const dashboard = fixture.nativeElement as HTMLElement;
    const content = dashboard.textContent ?? '';
    expect(content).toContain('Start assessment');
    expect(content).not.toContain('Start first assessment');
    expect(content).toContain('100%');
    expect(content).toContain('Assessment score: 100%');
    expect(content).toContain('Complete an assessment for your current target profession.');
    expect(content).toContain('Assessed profession: DevOps Engineer');
    expect(content).toContain('Your current target differs from this assessment.');
    expect(dashboard.querySelector('a[href="/assessments/12/results"]')).not.toBeNull();
    const skills = Array.from(dashboard.querySelectorAll('app-competency-result-row'));
    expect(skills.length).toBe(2);
    expect(skills[0].textContent).toContain('Kubernetes');
    expect(skills[1].textContent).toContain('Docker');
    expect(skills[0].textContent).toContain('Review orchestration.');
  });

  it('guides learners without a target when the curriculum profile is incomplete', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne(`${environment.apiUrl}/learners/me/learning-path/curriculum/active`)
      .flush(null, { status: 409, statusText: 'Conflict' });
    flushNoActiveSession(http);
    http.expectOne(`${environment.apiUrl}/users/me`).flush({
      id: 42, email: 'candidate@engineering.org', fullName: 'Candidate User',
      role: 'LEARNER', targetJobId: null,
    });
    fixture.detectChanges();
    const dashboard = fixture.nativeElement as HTMLElement;
    expect(dashboard.textContent).toContain('Select a target profession to access your learning path.');
    expect(dashboard.textContent).not.toContain('Learning path could not be loaded.');
  });

  it('shows recommendations from the active curriculum and retries path errors', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    const pathUrl = `${environment.apiUrl}/learners/me/learning-path/curriculum/active`;
    http.expectOne(pathUrl).flush(null, { status: 503, statusText: 'Unavailable' });
    flushNoActiveSession(http);
    http.expectOne(`${environment.apiUrl}/users/me`).flush({
      id: 42, email: 'candidate@engineering.org', fullName: 'Candidate User',
      role: 'LEARNER', targetJobId: null,
    });
    fixture.detectChanges();
    const dashboard = fixture.nativeElement as HTMLElement;
    expect(dashboard.textContent).toContain('Learning path could not be loaded.');
    fixture.componentInstance.retryCurriculum();
    const milestone = {
      milestoneId: 32, order: 2, resourceId: 9, title: 'Kubernetes for Absolute Beginners',
      provider: 'Udemy', resourceUrl: 'https://example.org/course', accessBadge: 'FREE',
      estimatedHours: 6, difficulty: 'BEGINNER', targetSkillId: 5,
      targetSkillName: 'Container Orchestration', observedLevel: null, targetLevel: 3,
      completed: false, completedAt: null,
    };
    http.expectOne(pathUrl).flush({
      curriculumId: 7, targetJobId: 1, targetJobTitle: 'DevOps Engineer',
      generatedAt: '2026-12-08T09:14:22Z', recommendationSource: 'ML_MODEL',
      modelStatus: 'ONLINE', modelVersion: 'v1',
      completedMilestones: 1, totalMilestones: 3, progressPercentage: 33,
      milestones: [
        milestone,
        { ...milestone, milestoneId: 31, order: 1, title: 'Docker fundamentals' },
        { ...milestone, milestoneId: 33, order: 3, title: 'Linux basics',
          completed: true, completedAt: '2026-12-15T10:00:00Z' },
      ],
    });
    fixture.detectChanges();
    expect(dashboard.textContent).toContain('Active path for DevOps Engineer');
    expect(dashboard.textContent).toContain('33% · 1 of 3 milestones completed');
    expect(dashboard.querySelector('[role="progressbar"]')?.getAttribute('aria-valuenow')).toBe('33');
    expect(dashboard.textContent).toContain('This path belongs to a different target profession.');
    expect(dashboard.textContent).toContain('Kubernetes for Absolute Beginners');
    expect(dashboard.textContent).toContain('Container Orchestration');
    expect(dashboard.querySelector('a[href="/learning-path"]')).not.toBeNull();
    const modules = Array.from(dashboard.querySelectorAll('ol li'));
    expect(modules.length).toBe(2);
    expect(modules[0].textContent).toContain('Docker fundamentals');
    expect(modules[0].textContent).toContain('Next milestone');
    expect(modules[1].textContent).toContain('Kubernetes for Absolute Beginners');
    expect(dashboard.textContent).not.toContain('Linux basics');
  });

  it('shows history errors while an assessment can be resumed', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne(`${environment.apiUrl}/learners/me/learning-path/curriculum/active`)
      .flush(null, { status: 404, statusText: 'Not Found' });
    http.expectOne(`${environment.apiUrl}/assessments/history`)
      .flush(null, { status: 503, statusText: 'Unavailable' });
    http.expectOne(`${environment.apiUrl}/assessments/sessions/active`).flush({
      assessmentId: 77, jobId: 1, targetJobTitle: 'DevOps Engineer',
      startedAt: '2026-12-01T10:00:00Z', questionBudget: 12, answeredQuestionCount: 5,
    });
    http.expectOne(`${environment.apiUrl}/users/me`).flush({
      id: 42, email: 'candidate@engineering.org', fullName: 'Candidate User',
      role: 'LEARNER', targetJobId: 1,
    });
    http.expectOne(`${environment.apiUrl}/jobs/1`).flush({
      id: 1, title: 'DevOps Engineer', category: 'Platform', skills: [], active: true,
    });
    fixture.detectChanges();
    const dashboard = fixture.nativeElement as HTMLElement;
    expect(dashboard.querySelector('a[href="/assessments/sessions/77"]')?.textContent).toContain('Resume');
    expect(dashboard.textContent).toContain('Assessment history could not be loaded.');
  });

  it('allows starting an assessment and retrying when history fails', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne(`${environment.apiUrl}/learners/me/learning-path/curriculum/active`).flush(null, { status: 404, statusText: 'Not Found' });
    http.expectOne(`${environment.apiUrl}/assessments/history`).flush(null, {
      status: 503, statusText: 'Service Unavailable',
    });
    http.expectOne(`${environment.apiUrl}/assessments/sessions/active`).flush(null);
    http.expectOne(`${environment.apiUrl}/users/me`).flush({
      id: 42, email: 'candidate@engineering.org', fullName: 'Candidate User',
      role: 'LEARNER', targetJobId: 1,
    });
    http.expectOne(`${environment.apiUrl}/jobs/1`).flush({
      id: 1, title: 'DevOps Engineer', category: 'Platform', skills: [], active: true,
    });
    fixture.detectChanges();
    const dashboard = fixture.nativeElement as HTMLElement;
    expect(dashboard.textContent).toContain('Assessment history could not be loaded.');
    expect(dashboard.querySelector('a[href="/assessments/start"]')).not.toBeNull();
    fixture.componentInstance.retryHistory();
    fixture.detectChanges();
    expect(dashboard.textContent).toContain('Checking assessment history...');
    expect(dashboard.textContent).not.toContain('Assessment history could not be loaded.');
    http.expectOne(`${environment.apiUrl}/assessments/history`).flush([]);
    fixture.detectChanges();
    expect(dashboard.textContent).toContain('Start first assessment');
  });

  it('shows assessment and history errors without a selected profession and retries independently', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne(`${environment.apiUrl}/learners/me/learning-path/curriculum/active`)
      .flush(null, { status: 404, statusText: 'Not Found' });
    http.expectOne(`${environment.apiUrl}/assessments/history`)
      .flush(null, { status: 503, statusText: 'Unavailable' });
    http.expectOne(`${environment.apiUrl}/assessments/sessions/active`)
      .flush(null, { status: 503, statusText: 'Unavailable' });
    http.expectOne(`${environment.apiUrl}/users/me`).flush({
      id: 42, email: 'candidate@engineering.org', fullName: 'Candidate User',
      role: 'LEARNER', targetJobId: null,
    });
    fixture.detectChanges();
    const dashboard = fixture.nativeElement as HTMLElement;
    expect(dashboard.textContent).toContain('Assessment history could not be loaded.');
    expect(dashboard.textContent).toContain('Your saved assessment could not be checked.');
    fixture.componentInstance.retryActiveAssessment();
    fixture.detectChanges();
    expect(fixture.componentInstance.activeAssessmentState().status).toBe('loading');
    http.expectOne(`${environment.apiUrl}/assessments/sessions/active`).flush(null);
    fixture.detectChanges();
    expect(dashboard.textContent).not.toContain('Your saved assessment could not be checked.');
    expect(dashboard.textContent).toContain('Assessment history could not be loaded.');
  });
});

function flushNoActiveSession(http: HttpTestingController): void {
  http.expectOne(`${environment.apiUrl}/assessments/history`).flush([]);
  http.expectOne(`${environment.apiUrl}/assessments/sessions/active`).flush(
    null,
    { status: 204, statusText: 'No Content' }
  );
}
