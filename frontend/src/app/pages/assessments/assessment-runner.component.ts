import { HttpErrorResponse } from '@angular/common/http';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  HostListener,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ConfirmationService } from 'primeng/api';
import { Button } from 'primeng/button';
import { EMPTY, Subject, catchError, concatMap, map, of, switchMap, tap } from 'rxjs';
import { AuthSessionService } from '../../features/auth/data-access/auth-session.service';
import { AssessmentSessionApiService } from '../../shared/data-access/assessment-session-api.service';
import { asProblemDetail } from '../../shared/data-access/problem-detail';
import {
  AssessmentAnswerSubmission,
  AssessmentQuestionItem,
  AssessmentSessionResponse,
} from '../../shared/domain/assessment-session.models';
import {
  AssessmentCompetencyStep,
  AssessmentCompetencyStepperComponent,
} from '../../shared/domain/competency-stepper/assessment-competency-stepper.component';
import { AssessmentProgressComponent } from '../../shared/domain/assessment-progress/assessment-progress.component';
import {
  AssessmentSaveState,
  AssessmentSaveStatusComponent,
} from '../../shared/domain/assessment-save-status/assessment-save-status.component';

type AssessmentRunnerState =
  | { readonly status: 'loading' }
  | { readonly status: 'no-target' }
  | { readonly status: 'error'; readonly message: string; readonly statusCode?: number }
  | { readonly status: 'ready'; readonly session: AssessmentSessionResponse };

interface SaveQueueItem {
  readonly assessmentId: number;
  readonly answer: AssessmentAnswerSubmission;
}

@Component({
  selector: 'app-assessment-runner',
  standalone: true,
  imports: [
    RouterLink,
    Button,
    AssessmentProgressComponent,
    AssessmentSaveStatusComponent,
    AssessmentCompetencyStepperComponent,
  ],
  templateUrl: './assessment-runner.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AssessmentRunnerComponent {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly api = inject(AssessmentSessionApiService);
  private readonly authSession = inject(AuthSessionService);
  private readonly confirmation = inject(ConfirmationService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly saveQueue = new Subject<SaveQueueItem>();

  readonly state = signal<AssessmentRunnerState>({ status: 'loading' });
  readonly currentIndex = signal(1);
  readonly selectedOptions = signal<ReadonlyMap<number, readonly number[]>>(new Map());
  readonly pendingSaveCount = signal(0);
  readonly failedAnswers = signal<ReadonlyMap<number, AssessmentAnswerSubmission>>(new Map());
  readonly lastSavedText = signal<string | null>(null);
  readonly saveErrorMessage = signal('Your answer could not be saved. Check your connection and retry.');
  readonly submissionError = signal<string | null>(null);
  readonly submitting = signal(false);

  readonly currentQuestion = computed<AssessmentQuestionItem | null>(() => {
    const current = this.state();
    return current.status === 'ready'
      ? current.session.questions[this.currentIndex() - 1] ?? null
      : null;
  });

  readonly answeredQuestionCount = computed<number>(() => {
    const current = this.state();
    if (current.status !== 'ready') {
      return 0;
    }
    return current.session.questions.filter((question) =>
      (this.selectedOptions().get(question.id) ?? []).length > 0
    ).length;
  });

  readonly competencySteps = computed<readonly AssessmentCompetencyStep[]>(() => {
    const current = this.state();
    if (current.status !== 'ready') {
      return [];
    }

    const groups = new Map<number, { name: string; questions: AssessmentQuestionItem[] }>();
    for (const question of current.session.questions) {
      const group = groups.get(question.skillId);
      if (group) {
        group.questions.push(question);
      } else {
        groups.set(question.skillId, { name: question.skillName, questions: [question] });
      }
    }

    const activeSkillId = this.currentQuestion()?.skillId;
    return [...groups.entries()].map(([skillId, group]) => {
      const answeredQuestionCount = group.questions.filter((question) =>
        (this.selectedOptions().get(question.id) ?? []).length > 0
      ).length;
      const state: AssessmentCompetencyStep['state'] =
        answeredQuestionCount === group.questions.length
          ? 'COMPLETED'
          : answeredQuestionCount > 0 || skillId === activeSkillId
            ? 'IN_PROGRESS'
            : 'NOT_STARTED';
      return {
        skillId,
        skillName: group.name,
        state,
        answeredQuestionCount,
        questionCount: group.questions.length,
      };
    });
  });

  readonly saveStatus = computed<AssessmentSaveState>(() => {
    if (this.pendingSaveCount() > 0) {
      return 'saving';
    }
    if (this.failedAnswers().size > 0) {
      return 'failed';
    }
    return this.lastSavedText() ? 'saved' : 'idle';
  });

  readonly canSubmit = computed<boolean>(() => {
    const current = this.state();
    return (
      current.status === 'ready' &&
      current.session.status === 'IN_PROGRESS' &&
      this.answeredQuestionCount() === current.session.questionBudget &&
      this.pendingSaveCount() === 0 &&
      this.failedAnswers().size === 0 &&
      !this.submitting()
    );
  });

  readonly canPause = computed<boolean>(() => {
    return this.pendingSaveCount() === 0 && this.failedAnswers().size === 0;
  });

  constructor() {
    this.saveQueue
      .pipe(
        concatMap(({ assessmentId, answer }) =>
          this.api.saveAnswer(assessmentId, answer).pipe(
            tap((saved) => this.onSaveSuccess(answer, saved.savedAt)),
            catchError((error: unknown) => {
              this.onSaveFailure(answer, error);
              return EMPTY;
            })
          )
        ),
        takeUntilDestroyed()
      )
      .subscribe();

    if (this.route.snapshot.data['startNew'] === true) {
      this.startNewAssessment();
    } else {
      this.loadSession(this.route.snapshot.paramMap.get('id'));
    }
  }

  isOptionSelected(questionId: number, optionId: number): boolean {
    return (this.selectedOptions().get(questionId) ?? []).includes(optionId);
  }

  toggleOption(question: AssessmentQuestionItem, optionId: number): void {
    const current = this.selectedOptions().get(question.id) ?? [];
    const next = current.includes(optionId)
      ? current.filter((selectedId) => selectedId !== optionId)
      : [...current, optionId].sort((left, right) => left - right);
    this.selectedOptions.update((answers) => new Map(answers).set(question.id, next));

    const state = this.state();
    if (state.status !== 'ready') {
      return;
    }

    const answer: AssessmentAnswerSubmission = {
      questionId: question.id,
      selectedOptionIds: next,
    };
    this.failedAnswers.update((failures) => {
      const updated = new Map(failures);
      updated.delete(question.id);
      return updated;
    });
    this.pendingSaveCount.update((count) => count + 1);
    this.saveQueue.next({ assessmentId: state.session.assessmentId, answer });
  }

  selectCompetency(skillId: number): void {
    const current = this.state();
    if (current.status !== 'ready') {
      return;
    }
    const index = current.session.questions.findIndex((question) => question.skillId === skillId);
    if (index >= 0) {
      this.currentIndex.set(index + 1);
    }
  }

  previousQuestion(): void {
    this.currentIndex.update((index) => Math.max(1, index - 1));
  }

  nextQuestion(): void {
    const current = this.state();
    if (current.status === 'ready') {
      this.currentIndex.update((index) => Math.min(current.session.questionBudget, index + 1));
    }
  }

  retryFailedSaves(): void {
    const current = this.state();
    if (current.status !== 'ready') {
      return;
    }
    const failures = [...this.failedAnswers().values()];
    if (failures.length === 0) {
      return;
    }
    this.failedAnswers.set(new Map());
    this.pendingSaveCount.update((count) => count + failures.length);
    for (const answer of failures) {
      this.saveQueue.next({ assessmentId: current.session.assessmentId, answer });
    }
  }

  submitAssessment(): void {
    const current = this.state();
    if (current.status !== 'ready' || !this.canSubmit()) {
      return;
    }

    const answers = current.session.questions.map((question) => ({
      questionId: question.id,
      selectedOptionIds: this.selectedOptions().get(question.id) ?? [],
    }));
    this.submitting.set(true);
    this.submissionError.set(null);
    this.api
      .submit(current.session.assessmentId, answers)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          void this.router.navigate(['/assessments', current.session.assessmentId, 'results']);
        },
        error: (error: unknown) => {
          const problem = error instanceof HttpErrorResponse ? asProblemDetail(error.error) : null;
          this.submissionError.set(
            problem?.detail ?? 'The assessment could not be submitted. Try again.'
          );
          this.submitting.set(false);
        },
      });
  }

  pauseAssessment(): void {
    if (!this.canPause()) {
      return;
    }
    this.confirmation.confirm({
      header: 'Pause assessment?',
      message: 'Your saved answers will remain available when you return from the dashboard.',
      acceptLabel: 'Pause and return',
      rejectLabel: 'Continue assessment',
      accept: () => {
        void this.router.navigate(['/dashboard']);
      },
    });
  }

  retryLoad(): void {
    if (this.route.snapshot.data['startNew'] === true) {
      this.startNewAssessment();
    } else {
      this.loadSession(this.route.snapshot.paramMap.get('id'));
    }
  }

  @HostListener('document:keydown', ['$event'])
  handleHotkeys(event: KeyboardEvent): void {
    if (event.key === 'Escape') {
      event.preventDefault();
      this.pauseAssessment();
      return;
    }

    const target = event.target;
    if (
      !(target instanceof HTMLElement) ||
      target.isContentEditable ||
      target.closest('button, input, textarea, select, a')
    ) {
      return;
    }

    const question = this.currentQuestion();
    if (!question) {
      return;
    }

    if (/^[1-4]$/.test(event.key)) {
      const option = question.options[Number(event.key) - 1];
      if (option) {
        event.preventDefault();
        this.toggleOption(question, option.id);
      }
      return;
    }

    if (event.key === 'Enter' && (this.selectedOptions().get(question.id) ?? []).length > 0) {
      event.preventDefault();
      const current = this.state();
      if (current.status === 'ready' && this.currentIndex() === current.session.questionBudget) {
        this.submitAssessment();
      } else {
        this.nextQuestion();
      }
    }
  }

  private startNewAssessment(): void {
    this.state.set({ status: 'loading' });
    this.api
      .getActiveSession()
      .pipe(
        switchMap((active) => {
          if (active) {
            return of(active.assessmentId);
          }

          const jobId = this.authSession.user()?.targetJobId;
          if (!jobId) {
            this.state.set({ status: 'no-target' });
            return EMPTY;
          }

          return this.api.start(jobId).pipe(map((session) => session.assessmentId));
        }),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe({
        next: (assessmentId) => {
          void this.router.navigate(['/assessments/sessions', assessmentId], {
            replaceUrl: true,
          });
        },
        error: (error: unknown) => this.setLoadError(error),
      });
  }

  private loadSession(rawId: string | null): void {
    const assessmentId = Number(rawId);
    if (!rawId || !Number.isInteger(assessmentId) || assessmentId <= 0) {
      this.state.set({
        status: 'error',
        statusCode: 404,
        message: 'The assessment session identifier is invalid.',
      });
      return;
    }

    this.state.set({ status: 'loading' });
    this.api
      .getSession(assessmentId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (session) => this.openSession(session),
        error: (error: unknown) => this.setLoadError(error),
      });
  }

  private openSession(session: AssessmentSessionResponse): void {
    if (session.status === 'COMPLETED') {
      void this.router.navigate(['/assessments', session.assessmentId, 'results']);
      return;
    }
    this.selectedOptions.set(
      new Map(session.questions.map((question) => [question.id, question.selectedOptionIds]))
    );
    this.state.set({ status: 'ready', session });
  }

  private setLoadError(error: unknown): void {
    const problem = error instanceof HttpErrorResponse ? asProblemDetail(error.error) : null;
    this.state.set({
      status: 'error',
      statusCode: error instanceof HttpErrorResponse ? error.status : undefined,
      message:
        problem?.detail ??
        'The assessment could not be loaded. Check your connection and try again.',
    });
  }

  private onSaveSuccess(answer: AssessmentAnswerSubmission, savedAt: string): void {
    this.pendingSaveCount.update((count) => Math.max(0, count - 1));
    this.failedAnswers.update((failures) => {
      const updated = new Map(failures);
      if (this.isCurrentAnswer(answer)) {
        updated.delete(answer.questionId);
      }
      return updated;
    });
    if (this.isCurrentAnswer(answer)) {
      this.lastSavedText.set(
        new Date(savedAt).toLocaleTimeString([], {
          hour: '2-digit',
          minute: '2-digit',
          second: '2-digit',
        })
      );
    }
  }

  private onSaveFailure(answer: AssessmentAnswerSubmission, error: unknown): void {
    this.pendingSaveCount.update((count) => Math.max(0, count - 1));
    if (!this.isCurrentAnswer(answer)) {
      return;
    }
    const problem = error instanceof HttpErrorResponse ? asProblemDetail(error.error) : null;
    this.saveErrorMessage.set(
      problem?.detail ?? 'Your answer could not be saved. Check your connection and retry.'
    );
    this.failedAnswers.update((failures) => new Map(failures).set(answer.questionId, answer));
  }

  private isCurrentAnswer(answer: AssessmentAnswerSubmission): boolean {
    const current = this.selectedOptions().get(answer.questionId) ?? [];
    return (
      current.length === answer.selectedOptionIds.length &&
      current.every((optionId, index) => optionId === answer.selectedOptionIds[index])
    );
  }
}
