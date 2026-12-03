import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter, Router } from '@angular/router';
import { ConfirmationService } from 'primeng/api';
import { of } from 'rxjs';
import { AuthSessionService } from '../../features/auth/data-access/auth-session.service';
import { AssessmentSessionApiService } from '../../shared/data-access/assessment-session-api.service';
import {
  AssessmentSessionResponse,
} from '../../shared/domain/assessment-session.models';
import { AssessmentResultResponse } from '../../shared/domain/assessment-results.models';
import { AssessmentRunnerComponent } from './assessment-runner.component';

describe('AssessmentRunnerComponent', () => {
  let fixture: ComponentFixture<AssessmentRunnerComponent>;
  let component: AssessmentRunnerComponent;
  let api: jasmine.SpyObj<AssessmentSessionApiService>;
  let authSession: AuthSessionService;
  let routeSnapshot: {
    data: Record<string, unknown>;
    paramMap: ReturnType<typeof convertToParamMap>;
  };

  const session: AssessmentSessionResponse = {
    assessmentId: 52,
    jobId: 8,
    targetJobTitle: 'DevOps Engineer',
    status: 'IN_PROGRESS',
    startedAt: '2026-12-01T10:00:00Z',
    questionBudget: 2,
    questions: [
      {
        id: 901,
        skillId: 4,
        skillName: 'Terraform',
        difficulty: 2,
        prompt: 'How should remote state be protected?',
        options: [
          { id: 0, text: 'Use state locking with a supported remote backend.' },
          { id: 1, text: 'Store state without locking.' },
          { id: 2, text: 'Commit state to the repository.' },
          { id: 3, text: 'Disable state refresh.' },
        ],
        selectedOptionIds: [],
      },
      {
        id: 902,
        skillId: 7,
        skillName: 'Docker',
        difficulty: 3,
        prompt: 'What is the purpose of a multi-stage build?',
        options: [
          { id: 0, text: 'Keep build tools out of the runtime image.' },
          { id: 1, text: 'Run every stage as privileged.' },
          { id: 2, text: 'Copy every build cache into production.' },
          { id: 3, text: 'Avoid specifying a base image.' },
        ],
        selectedOptionIds: [],
      },
    ],
  };

  const result: AssessmentResultResponse = {
    assessmentId: 52,
    targetJobId: 8,
    targetJobTitle: 'DevOps Engineer',
    completedAt: '2026-12-01T10:10:00Z',
    questionCount: 2,
    overallScorePercent: 100,
    overallReadinessIndex: 0.8,
    atTargetCount: 1,
    criticalGapsCount: 0,
    moderateGapsCount: 1,
    metBenchmarksCount: 1,
    provenance: null,
    skillScores: [
      {
        skillId: 4,
        skillName: 'Terraform',
        currentLevel: 3,
        targetLevel: 4,
        gap: -1,
        severity: 'MODERATE_GAP',
        rationale: 'Assessment evidence.',
      },
    ],
  };

  beforeEach(async () => {
    api = jasmine.createSpyObj<AssessmentSessionApiService>(
      'AssessmentSessionApiService',
      ['start', 'getActiveSession', 'getSession', 'saveAnswer', 'submit']
    );
    api.start.and.returnValue(of(session));
    api.getActiveSession.and.returnValue(of(null));
    api.getSession.and.returnValue(of(session));
    api.saveAnswer.and.callFake((_assessmentId, answer) =>
      of({ ...answer, savedAt: '2026-12-01T10:01:00Z' })
    );
    api.submit.and.returnValue(of(result));
    routeSnapshot = {
      data: { startNew: false },
      paramMap: convertToParamMap({ id: '52' }),
    };

    await TestBed.configureTestingModule({
      imports: [AssessmentRunnerComponent],
      providers: [
        provideRouter([]),
        ConfirmationService,
        { provide: AssessmentSessionApiService, useValue: api },
        {
          provide: ActivatedRoute,
          useValue: { snapshot: routeSnapshot },
        },
      ],
    }).compileComponents();

    authSession = TestBed.inject(AuthSessionService);
    authSession.end();
    authSession.start({
      token: 'test-token',
      tokenType: 'Bearer',
      expiresInSeconds: 3600,
      user: {
        id: 42,
        email: 'learner@example.org',
        fullName: 'Test Learner',
        role: 'LEARNER',
        targetJobId: 8,
      },
    });

    fixture = TestBed.createComponent(AssessmentRunnerComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => authSession.end());

  it('autosaves answer selections and exposes the saved state accessibly', () => {
    const input = (fixture.nativeElement as HTMLElement).querySelector(
      'input[type="checkbox"]'
    ) as HTMLInputElement;
    expect(input.getAttribute('aria-label')).toBeNull();
    expect(input.labels?.item(0)?.textContent).toContain(
      'Use state locking with a supported remote backend.'
    );

    component.toggleOption(session.questions[0], 0);
    fixture.detectChanges();

    expect(api.saveAnswer).toHaveBeenCalledWith(52, {
      questionId: 901,
      selectedOptionIds: [0],
    });
    expect(component.saveStatus()).toBe('saved');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Saved at');
  });

  it('submits the complete answer set and navigates to the diagnostic report', () => {
    const router = TestBed.inject(Router);
    const navigate = spyOn(router, 'navigate').and.resolveTo(true);

    component.toggleOption(session.questions[0], 0);
    component.nextQuestion();
    component.toggleOption(session.questions[1], 0);
    fixture.detectChanges();

    expect(component.canSubmit()).toBeTrue();
    component.submitAssessment();

    expect(api.submit).toHaveBeenCalledWith(52, [
      { questionId: 901, selectedOptionIds: [0] },
      { questionId: 902, selectedOptionIds: [0] },
    ]);
    expect(navigate).toHaveBeenCalledWith(['/assessments', 52, 'results']);
  });

  it('resumes the active session when the learner opens the start URL', () => {
    const navigate = spyOn(TestBed.inject(Router), 'navigate').and.resolveTo(true);
    routeSnapshot.data = { startNew: true };
    api.getActiveSession.and.returnValue(of({
      assessmentId: 52,
      jobId: 9,
      targetJobTitle: 'Previous profession',
      startedAt: session.startedAt,
      questionBudget: 2,
      answeredQuestionCount: 1,
    }));

    TestBed.createComponent(AssessmentRunnerComponent).detectChanges();

    expect(api.start).not.toHaveBeenCalled();
    expect(navigate).toHaveBeenCalledWith(['/assessments/sessions', 52], { replaceUrl: true });
  });

  it('replaces the start URL and reloads saved answers from the session URL', () => {
    const router = TestBed.inject(Router);
    const navigate = spyOn(router, 'navigate').and.resolveTo(true);
    routeSnapshot.data = { startNew: true };

    const startFixture = TestBed.createComponent(AssessmentRunnerComponent);
    startFixture.detectChanges();

    expect(api.start).toHaveBeenCalledOnceWith(8);
    expect(navigate).toHaveBeenCalledWith(['/assessments/sessions', 52], { replaceUrl: true });

    routeSnapshot.data = { startNew: false };
    const answerFixture = TestBed.createComponent(AssessmentRunnerComponent);
    answerFixture.detectChanges();
    answerFixture.componentInstance.toggleOption(session.questions[0], 0);

    expect(api.saveAnswer).toHaveBeenCalledWith(52, {
      questionId: 901,
      selectedOptionIds: [0],
    });

    const savedSession: AssessmentSessionResponse = {
      ...session,
      questions: session.questions.map((question) =>
        question.id === 901 ? { ...question, selectedOptionIds: [0] } : question
      ),
    };
    api.getSession.and.returnValue(of(savedSession));

    const reloadedFixture = TestBed.createComponent(AssessmentRunnerComponent);
    reloadedFixture.detectChanges();

    expect(api.getSession).toHaveBeenCalledTimes(3);
    expect(api.start).toHaveBeenCalledTimes(1);
    expect(reloadedFixture.componentInstance.isOptionSelected(901, 0)).toBeTrue();
  });
});
