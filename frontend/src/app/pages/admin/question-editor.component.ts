import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { AbstractControl, FormArray, FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Button } from 'primeng/button';
import { Checkbox } from 'primeng/checkbox';
import { InputText } from 'primeng/inputtext';
import { RadioButton } from 'primeng/radiobutton';
import { Select } from 'primeng/select';
import { Skeleton } from 'primeng/skeleton';
import { Textarea } from 'primeng/textarea';
import { Subject, catchError, finalize, forkJoin, map, of, startWith, switchMap } from 'rxjs';
import { FrameworkApiService } from '../../shared/data-access/framework-api.service';
import { QuestionApiService } from '../../shared/data-access/question-api.service';
import { COMPETENCY_LEVEL_METADATA, CompetencyLevel } from '../../shared/domain/competency.types';
import { Skill } from '../../shared/domain/framework.models';
import { AdminQuestionRequest } from '../../shared/domain/question.models';
import { ErrorStateComponent } from '../../shared/ui/error-state/error-state.component';
import { FormFieldComponent } from '../../shared/ui/form-field/form-field.component';

type EditorState =
  | { kind: 'loading' }
  | { kind: 'error'; message: string }
  | { kind: 'ready'; skills: Skill[]; archivedSkill?: Skill };

@Component({
  selector: 'app-question-editor',
  standalone: true,
  imports: [
    RouterLink, ReactiveFormsModule, Button, Checkbox, InputText, RadioButton, Select, Skeleton, Textarea,
    FormFieldComponent, ErrorStateComponent,
  ],
  templateUrl: './question-editor.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class QuestionEditorComponent {
  private readonly api = inject(QuestionApiService);
  private readonly framework = inject(FrameworkApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private readonly refresh = new Subject<void>();
  private readonly routeId = this.route.snapshot.paramMap.get('id');

  readonly id = this.routeId === null ? null : Number(this.routeId);
  readonly levels = Object.values(COMPETENCY_LEVEL_METADATA);
  readonly letters = ['A', 'B', 'C', 'D'];
  readonly form = new FormGroup({
    skillId: new FormControl<number | null>(null, Validators.required),
    difficulty: new FormControl<CompetencyLevel | null>(null, Validators.required),
    prompt: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.pattern(/\S/)] }),
    options: new FormArray(this.letters.map(() =>
      new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.pattern(/\S/)] }),
    )),
    multipleAnswers: new FormControl(false, { nonNullable: true }),
    correctOptionIndex: new FormControl<number | null>(null, Validators.required),
    correctOptionIndexes: new FormControl<number[]>({ value: [], disabled: true }, {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(2)],
    }),
    explanation: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.pattern(/\S/)] }),
  });
  readonly saving = signal(false);
  readonly saveError = signal('');
  readonly state = toSignal(
    this.refresh.pipe(
      startWith(undefined),
      switchMap(() => {
        if (this.id !== null && (!Number.isSafeInteger(this.id) || this.id < 1)) {
          return of<EditorState>({ kind: 'error', message: 'The question ID is invalid.' });
        }
        return forkJoin({
          skills: this.framework.skills(),
          question: this.id === null ? of(null) : this.api.get(this.id),
        }).pipe(
          map(({ skills, question }): EditorState => {
            const archivedSkill = skills.find((skill) => skill.id === question?.skillId && !skill.active);
            if (question) {
              const multipleAnswers = question.correctOptionIndexes.length > 1;
              this.form.reset({
                ...question,
                skillId: archivedSkill ? null : question.skillId,
                multipleAnswers,
              });
              this.form.controls.correctOptionIndex.reset({
                value: multipleAnswers ? null : question.correctOptionIndexes[0],
                disabled: multipleAnswers,
              });
              this.form.controls.correctOptionIndexes.reset({
                value: multipleAnswers ? question.correctOptionIndexes : [],
                disabled: !multipleAnswers,
              });
            }
            return { kind: 'ready', skills: skills.filter((skill) => skill.active), archivedSkill };
          }),
          catchError((error: unknown) =>
            of<EditorState>({ kind: 'error', message: this.problemMessage(error, 'The editor could not load.') }),
          ),
          startWith({ kind: 'loading' } satisfies EditorState),
        );
      }),
    ),
    { initialValue: { kind: 'loading' } satisfies EditorState },
  );

  retry(): void {
    this.refresh.next();
  }

  errorFor(control: AbstractControl, requiredMessage: string, limit?: number): string | undefined {
    if (!control.touched) return undefined;
    if (control.hasError('maxlength')) return `Use ${limit} characters or fewer.`;
    if (control.invalid) return requiredMessage;
    return undefined;
  }

  syncAnswerMode(): void {
    const { multipleAnswers, correctOptionIndex, correctOptionIndexes } = this.form.controls;

    if (multipleAnswers.value) {
      correctOptionIndexes.setValue(correctOptionIndex.value === null ? [] : [correctOptionIndex.value]);
      correctOptionIndex.disable();
      correctOptionIndexes.enable();
    } else {
      const indexes = correctOptionIndexes.value;
      correctOptionIndex.setValue(indexes.length === 1 ? indexes[0] : null);
      correctOptionIndexes.disable();
      correctOptionIndex.enable();
    }
    correctOptionIndex.markAsUntouched();
    correctOptionIndexes.markAsUntouched();
  }

  answerError(): string | undefined {
    return this.form.controls.multipleAnswers.value
      ? this.errorFor(this.form.controls.correctOptionIndexes, 'Select at least two correct answers.')
      : this.errorFor(this.form.controls.correctOptionIndex, 'Select the correct answer.');
  }

  isCorrectChoice(index: number): boolean {
    const { multipleAnswers, correctOptionIndex, correctOptionIndexes } = this.form.controls;
    return multipleAnswers.value ? correctOptionIndexes.value.includes(index) : correctOptionIndex.value === index;
  }

  save(): void {
    if (this.saving() || this.state().kind !== 'ready') return;

    this.saveError.set('');
    const { skillId, difficulty, prompt, options, multipleAnswers, correctOptionIndex, correctOptionIndexes, explanation } =
      this.form.getRawValue();
    const selected = multipleAnswers ? correctOptionIndexes : [correctOptionIndex].filter((index) => index !== null);
    if (this.form.invalid || skillId === null || difficulty === null) {
      this.form.markAllAsTouched();
      return;
    }

    const choices = options.map((option) => option.trim());
    if (new Set(choices).size !== choices.length) {
      this.saveError.set('Enter four distinct answer choices.');
      return;
    }

    const request: AdminQuestionRequest = {
      skillId,
      difficulty,
      prompt: prompt.trim(),
      options: choices,
      correctOptionIndexes: selected,
      explanation: explanation.trim(),
    };
    const save = this.id === null ? this.api.create(request) : this.api.update(this.id, request);
    this.saving.set(true);
    save.pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.saving.set(false)),
    ).subscribe({
      next: () => void this.router.navigate(['/admin/questions']),
      error: (error: unknown) => this.saveError.set(this.problemMessage(error, 'The question could not be saved. Try again.')),
    });
  }

  private problemMessage(error: unknown, fallback: string): string {
    const body: unknown = error instanceof HttpErrorResponse ? error.error : null;
    return typeof body === 'object' && body !== null && 'detail' in body && typeof body.detail === 'string'
      ? body.detail
      : fallback;
  }
}
