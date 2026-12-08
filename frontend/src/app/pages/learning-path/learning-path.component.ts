import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Button } from 'primeng/button';
import { Skeleton } from 'primeng/skeleton';
import { Subscription } from 'rxjs';
import { LearningPathApiService } from '../../shared/data-access/learning-path-api.service';
import { asProblemDetail } from '../../shared/data-access/problem-detail';
import { LearningPathResponse, RecommendedCourse } from '../../shared/domain/learning-path.models';
import { ProvenanceIndicatorComponent } from '../../shared/domain/provenance-indicator/provenance-indicator.component';
import { EmptyStateComponent } from '../../shared/ui/empty-state/empty-state.component';
import { ErrorStateComponent } from '../../shared/ui/error-state/error-state.component';

export type LearningPathState =
  | { status: 'loading' }
  | { status: 'ready'; path: LearningPathResponse }
  | { status: 'unavailable'; message: string }
  | { status: 'conflict'; message: string }
  | { status: 'error'; message: string; statusCode?: number };

const DEFAULT_MAX_RECOMMENDATIONS = 5;

@Component({
  selector: 'app-learning-path',
  standalone: true,
  imports: [Button, Skeleton, EmptyStateComponent, ErrorStateComponent, ProvenanceIndicatorComponent],
  templateUrl: './learning-path.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LearningPathComponent {
  private readonly api = inject(LearningPathApiService);
  private readonly destroyRef = inject(DestroyRef);
  private activeLoad?: Subscription;

  readonly state = signal<LearningPathState>({ status: 'loading' });

  /**
   * Provenance is derived only from a successful response. The unavailable state exposes nothing, so
   * the UI can never display ML_MODEL or RULE_ENGINE while the service is down.
   */
  readonly provenance = computed(() => {
    const current = this.state();
    return current.status === 'ready' ? current.path : null;
  });

  readonly courses = computed<readonly RecommendedCourse[]>(() => {
    const current = this.state();
    return current.status === 'ready' ? current.path.recommendations : [];
  });

  constructor() {
    this.load();
  }

  load(): void {
    this.activeLoad?.unsubscribe();
    this.state.set({ status: 'loading' });

    this.activeLoad = this.api
      .requestLearningPath(DEFAULT_MAX_RECOMMENDATIONS)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (path) => this.state.set({ status: 'ready', path }),
        error: (error: unknown) => this.state.set(this.toFailureState(error)),
      });
  }

  retry(): void {
    this.load();
  }

  private toFailureState(error: unknown): LearningPathState {
    const problem = error instanceof HttpErrorResponse ? asProblemDetail(error.error) : null;

    if (LearningPathApiService.isUnavailable(error)) {
      return {
        status: 'unavailable',
        message:
          problem?.detail ??
          'The recommendation engine is currently unavailable. Please retry later.',
      };
    }

    if (error instanceof HttpErrorResponse && error.status === 409) {
      return {
        status: 'conflict',
        message:
          problem?.detail ??
          'Complete an assessment for your target profession before requesting a learning path.',
      };
    }

    const statusCode = error instanceof HttpErrorResponse ? error.status : undefined;
    return {
      status: 'error',
      statusCode,
      message:
        problem?.detail ??
        'The learning path could not be loaded. Verify your connection and try again.',
    };
  }
}
