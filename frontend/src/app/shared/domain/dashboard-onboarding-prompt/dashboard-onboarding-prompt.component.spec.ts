import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { ActiveAssessmentSessionResponse } from '../assessment-session.models';
import { JobDetail } from '../framework.models';
import { DashboardOnboardingState, TargetProfessionStatus } from '../learner-dashboard.models';
import { DashboardOnboardingPromptComponent } from './dashboard-onboarding-prompt.component';

const PROFESSION: JobDetail = {
  id: 1,
  title: 'DevOps Engineer',
  description: 'Platform delivery and operations.',
  category: 'Platform',
  active: true,
  skills: [{ skillId: 10, name: 'Docker', targetLevel: 4 }],
};

const SESSION: ActiveAssessmentSessionResponse = {
  assessmentId: 77,
  jobId: 1,
  targetJobTitle: 'DevOps Engineer',
  startedAt: '2026-12-01T10:00:00Z',
  questionBudget: 12,
  answeredQuestionCount: 5,
};

describe('DashboardOnboardingPromptComponent', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [DashboardOnboardingPromptComponent],
      providers: [provideRouter([])],
    });
  });

  function render(
    onboardingState: DashboardOnboardingState,
    targetProfessionStatus: TargetProfessionStatus,
    targetProfession: JobDetail | null = null,
    activeSession: ActiveAssessmentSessionResponse | null = null
  ): HTMLElement {
    const fixture = TestBed.createComponent(DashboardOnboardingPromptComponent);
    fixture.componentRef.setInput('onboardingState', onboardingState);
    fixture.componentRef.setInput('targetProfessionStatus', targetProfessionStatus);
    fixture.componentRef.setInput('targetProfession', targetProfession);
    fixture.componentRef.setInput('activeSession', activeSession);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('prompts for a target profession when none is selected', () => {
    const element = render('SELECT_TARGET_PROFESSION', 'NONE');
    const content = element.textContent ?? '';
    expect(content).toContain('Select your target profession');
    expect(content).toContain('BASELINE MISSING');
    expect(element.querySelector('a[href="/jobs"]')).not.toBeNull();
  });

  it('prompts to replace an archived profession', () => {
    const content = render('SELECT_TARGET_PROFESSION', 'ARCHIVED').textContent ?? '';
    expect(content).toContain('Select an active target profession');
  });

  it('offers to start the first assessment when the baseline is ready', () => {
    const element = render('START_FIRST_ASSESSMENT', 'ACTIVE', PROFESSION);
    const content = element.textContent ?? '';
    expect(content).toContain('Run your first diagnostic assessment');
    expect(content).toContain('BASELINE READY');
    expect(element.querySelector('a[href="/assessments/start"]')).not.toBeNull();
    expect(element.querySelector('a[href="/jobs/1"]')).not.toBeNull();
  });

  it('offers to resume an in-progress assessment with progress', () => {
    const element = render('RESUME_FIRST_ASSESSMENT', 'ACTIVE', PROFESSION, SESSION);
    const content = element.textContent ?? '';
    expect(content).toContain('Resume your diagnostic assessment');
    expect(content).toContain('ASSESSMENT IN PROGRESS');
    expect(content).toContain('5/12 answered');
    expect(element.querySelector('a[href="/assessments/sessions/77"]')).not.toBeNull();
  });
});
