import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { Button } from 'primeng/button';
import { LearningCurriculumApiService } from '../../shared/data-access/learning-curriculum-api.service';
import { asProblemDetail } from '../../shared/data-access/problem-detail';
import {
  CurriculumMilestone,
  LearningCurriculum,
} from '../../shared/domain/learning-curriculum.models';
import {
  LearningMilestoneComponent,
  LearningMilestoneData,
  LearningResourceItem,
} from '../../shared/domain/learning-milestone/learning-milestone.component';

export type LearningPathState =
  | { readonly status: 'loading' }
  | { readonly status: 'empty' }
  | { readonly status: 'forbidden' }
  | { readonly status: 'error'; readonly message: string; readonly statusCode?: number }
  | { readonly status: 'ready'; readonly curriculum: LearningCurriculum };

type MilestoneToggle = 'toggling' | 'failed';
type GenerationError = { message: string; unavailable: boolean };

@Component({
  selector: 'app-learning-path',
  standalone: true,
  imports: [RouterLink, Button, LearningMilestoneComponent],
  templateUrl: './learning-path.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LearningPathComponent {
  private readonly api = inject(LearningCurriculumApiService);
  private readonly destroyRef = inject(DestroyRef);

  readonly state = signal<LearningPathState>({ status: 'loading' });
  readonly milestoneStates = signal<ReadonlyMap<number, MilestoneToggle>>(new Map());
  readonly toggleError = signal<string | null>(null);
  readonly generating = signal(false);
  readonly generateError = signal<GenerationError | null>(null);

  readonly milestones = computed<readonly LearningMilestoneData[]>(() => {
    const current = this.state();
    return current.status === 'ready' ? current.curriculum.milestones.map(toMilestoneData) : [];
  });

  readonly completedMilestones = computed<number>(() => {
    const current = this.state();
    return current.status === 'ready' ? current.curriculum.completedMilestones : 0;
  });

  readonly progressPercentage = computed<number>(() => {
    const current = this.state();
    return current.status === 'ready' ? current.curriculum.progressPercentage : 0;
  });

  readonly remainingHours = computed<number>(() => {
    const current = this.state();
    if (current.status !== 'ready') {
      return 0;
    }
    return current.curriculum.milestones
      .filter((milestone) => !milestone.completed)
      .reduce((total, milestone) => total + milestone.estimatedHours, 0);
  });

  readonly progressLabel = computed<string>(() => {
    const current = this.state();
    if (current.status !== 'ready') {
      return '';
    }
    const { completedMilestones: completed, totalMilestones: total } = current.curriculum;
    return `${completed} of ${total} milestones completed`;
  });

  readonly lastCompletionLabel = computed<string | null>(() => {
    const current = this.state();
    if (current.status !== 'ready') {
      return null;
    }
    const completions = current.curriculum.milestones
      .map((milestone) => milestone.completedAt)
      .filter((value): value is string => value !== null)
      .sort();
    if (completions.length === 0) {
      return null;
    }
    return formatCompletionDate(completions[completions.length - 1]);
  });

  constructor() {
    this.load();
  }

  isToggling(milestoneId: number): boolean {
    return this.milestoneStates().get(milestoneId) === 'toggling';
  }

  hasFailed(milestoneId: number): boolean {
    return this.milestoneStates().get(milestoneId) === 'failed';
  }

  reload(): void {
    this.load();
  }

  generate(): void {
    if (this.generating() || this.milestoneStates().size > 0) {
      return;
    }
    this.generating.set(true);
    this.generateError.set(null);
    this.api
      .generate(10)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (curriculum) => {
          this.generating.set(false);
          this.milestoneStates.set(new Map());
          this.state.set({ status: 'ready', curriculum });
        },
        error: (error: unknown) => {
          this.generating.set(false);
          this.generateError.set({
            message: problemMessage(error, 'Your learning path could not be generated. Try again.'),
            unavailable: error instanceof HttpErrorResponse && error.status === 503,
          });
        },
      });
  }

  toggleMilestone(milestoneId: number, completed: boolean): void {
    if (this.generating() || this.milestoneStates().size > 0) {
      return;
    }
    this.markMilestone(milestoneId, 'toggling');
    this.api
      .setMilestoneCompletion(milestoneId, { completed })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (curriculum) => {
          this.milestoneStates.set(new Map());
          this.toggleError.set(null);
          this.state.set({ status: 'ready', curriculum });
        },
        error: (error: unknown) => {
          this.markMilestone(milestoneId, 'failed');
          this.toggleError.set(
            problemMessage(error, 'The milestone state could not be saved. Try again.')
          );
        },
      });
  }

  dismissToggleError(): void {
    this.toggleError.set(null);
    this.milestoneStates.set(new Map());
  }

  private load(): void {
    this.state.set({ status: 'loading' });
    this.toggleError.set(null);
    this.api
      .getActive()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (curriculum) => this.state.set({ status: 'ready', curriculum }),
        error: (error: unknown) => {
          if (error instanceof HttpErrorResponse && error.status === 404) {
            this.state.set({ status: 'empty' });
            return;
          }
          if (error instanceof HttpErrorResponse && error.status === 403) {
            this.state.set({ status: 'forbidden' });
            return;
          }
          this.state.set({
            status: 'error',
            statusCode: error instanceof HttpErrorResponse ? error.status : undefined,
            message: problemMessage(
              error,
              'Your learning path could not be loaded. Check your connection and try again.'
            ),
          });
        },
      });
  }

  private markMilestone(milestoneId: number, kind: MilestoneToggle): void {
    this.milestoneStates.update((states) => new Map(states).set(milestoneId, kind));
  }
}

function toMilestoneData(milestone: CurriculumMilestone): LearningMilestoneData {
  return {
    competencyId: milestone.milestoneId,
    competencyName: milestone.targetSkillName,
    targetLevel: milestone.targetLevel,
    observedLevel: milestone.observedLevel,
    resources: [toResourceItem(milestone)],
    step: milestone.order,
  };
}

function toResourceItem(milestone: CurriculumMilestone): LearningResourceItem {
  return {
    courseId: String(milestone.milestoneId),
    title: milestone.title,
    provider: milestone.provider,
    url: milestone.resourceUrl,
    difficulty: milestone.difficulty,
    access: milestone.accessBadge,
    durationHours: milestone.estimatedHours,
    completed: milestone.completed,
  };
}

function problemMessage(error: unknown, fallback: string): string {
  const problem = error instanceof HttpErrorResponse ? asProblemDetail(error.error) : null;
  return problem?.detail ?? fallback;
}

function formatCompletionDate(value: string): string {
  const parsed = new Date(value);
  if (!Number.isFinite(parsed.getTime())) {
    return value;
  }
  return parsed.toISOString().slice(0, 10);
}
