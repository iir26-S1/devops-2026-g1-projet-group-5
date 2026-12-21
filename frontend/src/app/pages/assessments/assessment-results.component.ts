import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { DatePipe, PercentPipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Button } from 'primeng/button';
import { Skeleton } from 'primeng/skeleton';
import { Subscription } from 'rxjs';
import { AssessmentResultsApiService } from '../../shared/data-access/assessment-results-api.service';
import { asProblemDetail } from '../../shared/data-access/problem-detail';
import {
  AssessmentResultResponse,
  DiagnosticGapSeverity,
  DiagnosticProvenance,
  SkillScore,
} from '../../shared/domain/assessment-results.models';
import { CompetencyResultRowComponent } from '../../shared/domain/competency-result-row/competency-result-row.component';
import { ProvenanceIndicatorComponent } from '../../shared/domain/provenance-indicator/provenance-indicator.component';
import { EmptyStateComponent } from '../../shared/ui/empty-state/empty-state.component';
import { ErrorStateComponent } from '../../shared/ui/error-state/error-state.component';

export type AssessmentResultsState =
  | { status: 'loading' }
  | { status: 'ready'; result: AssessmentResultResponse }
  | { status: 'not-found'; message: string }
  | { status: 'error'; message: string; statusCode?: number };

const SEVERITY_ORDER: Readonly<Record<DiagnosticGapSeverity, number>> = {
  CRITICAL_GAP: 0,
  MODERATE_GAP: 1,
  BENCHMARK_MET: 2,
};

@Component({
  selector: 'app-assessment-results',
  standalone: true,
  imports: [
    RouterLink,
    DatePipe,
    PercentPipe,
    Button,
    Skeleton,
    EmptyStateComponent,
    ErrorStateComponent,
    ProvenanceIndicatorComponent,
    CompetencyResultRowComponent,
  ],
  templateUrl: './assessment-results.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AssessmentResultsComponent {
  private readonly route = inject(ActivatedRoute);
  private readonly resultsApi = inject(AssessmentResultsApiService);
  private readonly destroyRef = inject(DestroyRef);
  private activeLoad?: Subscription;

  readonly state = signal<AssessmentResultsState>({ status: 'loading' });
  readonly history = signal<readonly AssessmentResultResponse[]>([]);
  readonly comparisonId = signal<number | null>(null);

  readonly sortedScores = computed<readonly SkillScore[]>(() => {
    const current = this.state();
    if (current.status !== 'ready') {
      return [];
    }

    return [...current.result.skillScores].sort((a, b) => {
      const rankDiff = SEVERITY_ORDER[a.severity] - SEVERITY_ORDER[b.severity];
      if (rankDiff !== 0) {
        return rankDiff;
      }
      if (a.gap !== b.gap) {
        return a.gap - b.gap;
      }
      return a.skillName.localeCompare(b.skillName);
    });
  });

  readonly formattedCompletedAt = computed<string>(() => {
    const current = this.state();
    if (current.status !== 'ready') {
      return '';
    }
    const parsed = new Date(current.result.completedAt);
    if (Number.isNaN(parsed.getTime())) {
      return current.result.completedAt;
    }
    return parsed.toISOString().replace('T', ' ').slice(0, 16) + ' UTC';
  });

  readonly readinessPercent = computed<number>(() => {
    const current = this.state();
    if (current.status !== 'ready') {
      return 0;
    }
    return Math.round(current.result.overallReadinessIndex * 100);
  });

  constructor() {
    this.route.paramMap.pipe(takeUntilDestroyed()).subscribe((params) => {
      this.loadResults(params.get('id'));
    });
  }

  loadHistory(currentId: number): void {
    this.resultsApi.getHistory().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (reports) => {
        const previous = reports.filter((report) => report.assessmentId !== currentId);
        this.history.set(previous);
        this.comparisonId.set(previous[0]?.assessmentId ?? null);
      },
      error: () => this.history.set([]),
    });
  }

  selectComparison(value: string): void {
    const id = Number(value);
    this.comparisonId.set(Number.isInteger(id) && id > 0 ? id : null);
  }

  comparisonReport(): AssessmentResultResponse | null {
    const id = this.comparisonId();
    return this.history().find((report) => report.assessmentId === id) ?? null;
  }

  deltaFor(skillId: number): number | null {
    const current = this.state();
    const previous = this.comparisonReport();
    if (current.status !== 'ready' || !previous) return null;
    const oldScore = previous.skillScores.find((score) => score.skillId === skillId);
    const newScore = current.result.skillScores.find((score) => score.skillId === skillId);
    return oldScore && newScore ? newScore.currentLevel - oldScore.currentLevel : null;
  }

  loadResults(rawId: string | null): void {
    this.activeLoad?.unsubscribe();
    this.activeLoad = undefined;

    if (!rawId) {
      this.state.set({ status: 'not-found', message: 'Missing assessment identifier.' });
      return;
    }

    const assessmentId = Number(rawId);
    if (!Number.isInteger(assessmentId) || assessmentId <= 0) {
      this.state.set({ status: 'not-found', message: 'Invalid assessment identifier.' });
      return;
    }

    this.state.set({ status: 'loading' });

    this.activeLoad = this.resultsApi
      .getResults(assessmentId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (result) => {
          this.state.set({ status: 'ready', result });
          this.loadHistory(result.assessmentId);
        },
        error: (error: unknown) => {
          const problem = error instanceof HttpErrorResponse ? asProblemDetail(error.error) : null;
          if (error instanceof HttpErrorResponse && error.status === 404) {
            this.state.set({
              status: 'not-found',
              message:
                problem?.detail ??
                'The requested assessment diagnostic report could not be found.',
            });
          } else if (error instanceof HttpErrorResponse && error.status === 403) {
            this.state.set({
              status: 'error',
              statusCode: 403,
              message:
                problem?.detail ??
                'You are not authorized to inspect this assessment diagnostic report.',
            });
          } else {
            const statusCode = error instanceof HttpErrorResponse ? error.status : undefined;
            this.state.set({
              status: 'error',
              statusCode,
              message:
                problem?.detail ??
                'Diagnostic report could not be loaded. Verify your connection and try again.',
            });
          }
        },
      });
  }

  retry(): void {
    this.loadResults(this.route.snapshot.paramMap.get('id'));
  }

  provenanceSummary(provenance: DiagnosticProvenance): string {
    if (provenance.summary) {
      return provenance.summary;
    }
    if (provenance.recommendationSource === 'RULE_ENGINE') {
      return 'Gaps are ordered deterministically by deficit severity and validated competency prerequisites.';
    }
    return 'Gaps are ranked by role criticality, delta magnitude, and validated prerequisite order.';
  }

  downloadReport(): void {
    const current = this.state();
    if (current.status !== 'ready') {
      return;
    }

    const blob = new Blob([JSON.stringify(current.result, null, 2)], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = `skillgap-assessment-${current.result.assessmentId}-report.json`;
    anchor.click();
    URL.revokeObjectURL(url);
  }
}

