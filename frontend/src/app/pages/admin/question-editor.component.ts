import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { AbstractControl, FormBuilder, FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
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
import { ErrorStateComponent } from '../../shared/ui/error-state/error-state.component';
import { FormFieldComponent } from '../../shared/ui/form-field/form-field.component';

type EditorData = { skills: Skill[]; archived?: Skill; error?: string };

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
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private readonly builder = inject(FormBuilder).nonNullable;
  private readonly routeId = inject(ActivatedRoute).snapshot.paramMap.get('id');
  readonly id = this.routeId === null ? null : Number(this.routeId);
  readonly reload = new Subject<void>();
  readonly levels = Object.values(COMPETENCY_LEVEL_METADATA);
  readonly letters = ['A', 'B', 'C', 'D'];
  readonly form = this.builder.group({
    skillId: new FormControl<number | null>(null, Validators.required),
    difficulty: new FormControl<CompetencyLevel | null>(null, Validators.required),
    prompt: this.text(4000),
    options: this.builder.array(this.letters.map(() => this.text(1000))),
    multiple: false,
    correct: new FormControl<number | number[] | null>(null),
    explanation: this.text(4000),
  });
  readonly saving = signal(false);
  readonly saveError = signal('');
  readonly editor = toSignal(this.reload.pipe(
    startWith(undefined),
    switchMap(() => forkJoin({
      skills: this.framework.skills(),
      question: this.id === null ? of(null) : this.api.get(this.id),
    }).pipe(
      map(({ skills, question }): EditorData => {
        const archived = skills.find(skill => skill.id === question?.skillId && !skill.active);
        if (question) {
          const answers = question.correctOptionIndexes;
          this.form.reset({
            ...question, skillId: archived ? null : question.skillId,
            multiple: answers.length > 1, correct: answers.length > 1 ? answers : answers[0],
          });
        }
        return { skills: skills.filter(skill => skill.active), archived };
      }),
      catchError((error: unknown) => of<EditorData>({ skills: [], error: this.problem(error, 'The editor could not load.') })),
      startWith(undefined),
    )),
  ));

  private text(limit: number) {
    return this.builder.control('', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(limit)]);
  }

  error(control: AbstractControl, required: string): string | undefined {
    if (!control.touched || control.valid) return undefined;
    return control.hasError('maxlength') ? 'This field is too long.' : required;
  }

  choiceError(choice: FormControl<string>): string | undefined {
    const value = choice.value.trim();
    const duplicate = choice.touched && !!value && this.form.controls.options.controls.some(
      other => other !== choice && other.value.trim() === value,
    );
    return this.error(choice, 'Enter an answer choice.') ?? (duplicate ? 'Enter a different answer choice.' : undefined);
  }

  answers(): number[] {
    const value = this.form.controls.correct.value;
    return Array.isArray(value) ? value : value === null ? [] : [value];
  }

  changeMode(): void {
    const answers = this.answers();
    this.form.controls.correct.reset(this.form.controls.multiple.value ? answers : answers.length === 1 ? answers[0] : null);
  }

  answerError(): string | undefined {
    const { correct, multiple } = this.form.controls;
    const count = this.answers().length;
    if (!correct.touched || (multiple.value ? count >= 2 : count === 1)) return undefined;
    return multiple.value ? 'Select at least two correct answers.' : 'Select the correct answer.';
  }

  save(): void {
    if (this.saving() || !this.editor()?.skills.length) return;
    this.saveError.set('');
    this.form.markAllAsTouched();
    const { skillId, difficulty, prompt, options, explanation } = this.form.getRawValue();
    if (this.form.invalid || this.answerError() || skillId === null || difficulty === null ||
        this.form.controls.options.controls.some(choice => this.choiceError(choice))) return;
    const request = {
      skillId, difficulty, prompt: prompt.trim(), options: options.map(option => option.trim()),
      correctOptionIndexes: this.answers(), explanation: explanation.trim(),
    };
    const save = this.id === null ? this.api.create(request) : this.api.update(this.id, request);
    this.saving.set(true);
    save.pipe(takeUntilDestroyed(this.destroyRef), finalize(() => this.saving.set(false))).subscribe({
      next: () => void this.router.navigate(['/admin/questions']),
      error: (error: unknown) => this.saveError.set(this.problem(error, 'The question could not be saved. Try again.')),
    });
  }

  private problem(error: unknown, fallback: string): string {
    const body: unknown = error instanceof HttpErrorResponse ? error.error : null;
    return typeof body === 'object' && body !== null && 'detail' in body && typeof body.detail === 'string'
      ? body.detail : fallback;
  }
}
