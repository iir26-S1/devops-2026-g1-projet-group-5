import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Button, ButtonDirective } from 'primeng/button';
import { AssessmentResultResponse } from '../assessment-results.models';
import { StatusIndicatorComponent } from '../../ui/status-indicator/status-indicator.component';

export type ReadinessTrend = 'improved' | 'declined' | 'unchanged' | 'baseline';

@Component({
  selector: 'app-dashboard-readiness-summary',
  standalone: true,
  imports: [RouterLink, Button, ButtonDirective, StatusIndicatorComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section
      aria-labelledby="readiness-heading"
      class="border-y border-surface-200 py-6 grid gap-6 md:gap-12 md:grid-cols-[minmax(0,20rem)_1fr]">
      <div class="flex flex-col gap-2">
        <span class="text-[11px] font-mono font-medium uppercase tracking-wide text-surface-500">
          ROLE READINESS
        </span>
        <p class="m-0 font-mono text-4xl font-semibold leading-none tracking-tight text-surface-900">
          {{ readinessPercent() }}<span class="text-xl text-surface-500">%</span>
        </p>
        <div class="flex items-center gap-2 flex-wrap">
          <app-status-indicator
            [variant]="trendVariant()"
            [label]="trendLabel()"
            [glyph]="trendGlyph()">
          </app-status-indicator>
          <span class="font-mono text-xs font-semibold text-surface-700">{{ deltaLabel() }}</span>
        </div>
        <p class="m-0 text-[13px] text-surface-600 font-sans leading-relaxed">
          @if (previousReadinessIndex() !== null) {
            Previous assessment readiness {{ previousPercent() }}%.
          } @else {
            This is your baseline assessment for {{ latest().targetJobTitle }}.
          }
        </p>
      </div>

      <div class="flex flex-col gap-4">
        <div class="flex flex-col gap-1">
          <span class="text-[11px] font-mono font-medium uppercase tracking-wide text-surface-500">
            LATEST DIAGNOSTIC
          </span>
          <p class="m-0 text-lg font-semibold tracking-tight text-surface-900 font-sans">
            {{ latest().targetJobTitle }}
          </p>
          <p class="m-0 text-[11px] font-mono font-medium uppercase tracking-wide text-surface-500">
            ASSESSMENT #{{ latest().assessmentId }} · COMPLETED {{ formattedCompletedAt() }} ·
            {{ latest().questionCount }} QUESTIONS
          </p>
        </div>

        <dl class="m-0 grid grid-cols-2 gap-x-6 gap-y-3 sm:grid-cols-4">
          <div class="flex flex-col gap-0.5">
            <dt class="text-[11px] font-mono font-medium uppercase tracking-wide text-surface-500">
              Met benchmarks
            </dt>
            <dd class="m-0 font-mono text-base font-semibold text-emerald-700">
              {{ latest().metBenchmarksCount }}
            </dd>
          </div>
          <div class="flex flex-col gap-0.5">
            <dt class="text-[11px] font-mono font-medium uppercase tracking-wide text-surface-500">
              Critical gaps
            </dt>
            <dd class="m-0 font-mono text-base font-semibold text-red-600">
              {{ latest().criticalGapsCount }}
            </dd>
          </div>
          <div class="flex flex-col gap-0.5">
            <dt class="text-[11px] font-mono font-medium uppercase tracking-wide text-surface-500">
              Moderate gaps
            </dt>
            <dd class="m-0 font-mono text-base font-semibold text-amber-700">
              {{ latest().moderateGapsCount }}
            </dd>
          </div>
          <div class="flex flex-col gap-0.5">
            <dt class="text-[11px] font-mono font-medium uppercase tracking-wide text-surface-500">
              Score
            </dt>
            <dd class="m-0 font-mono text-base font-semibold text-surface-900">
              {{ scorePercent() }}%
            </dd>
          </div>
        </dl>

        <div class="flex items-center gap-3 flex-wrap pt-1">
          <a [routerLink]="['/assessments', latest().assessmentId, 'results']" class="no-underline">
            <p-button
              label="Open full diagnostic"
              icon="pi pi-arrow-right"
              iconPos="right"
              severity="primary"
              size="small"
              styleClass="min-h-11 rounded-sm font-sans">
            </p-button>
          </a>
          @let sessionId = activeAssessmentId();
          <a
            pButton
            [routerLink]="sessionId === null ? ['/assessments/start'] : ['/assessments/sessions', sessionId]"
            severity="secondary"
            [outlined]="true"
            size="small"
            class="min-h-11 rounded-sm font-sans no-underline">
            {{ sessionId === null ? 'Run new assessment' : 'Resume assessment' }}
          </a>
        </div>
      </div>
    </section>
  `,
})
export class DashboardReadinessSummaryComponent {
  readonly activeAssessmentId = input<number | null>(null);
  readonly latest = input.required<AssessmentResultResponse>();
  readonly previousReadinessIndex = input<number | null>(null);
  readonly readinessDelta = input<number | null>(null);

  readonly readinessPercent = computed<number>(() =>
    Math.round(this.latest().overallReadinessIndex * 100)
  );

  readonly previousPercent = computed<number>(() => {
    const previous = this.previousReadinessIndex();
    return previous === null ? 0 : Math.round(previous * 100);
  });

  readonly scorePercent = computed<number>(() => Math.round(this.latest().overallScorePercent));

  readonly trend = computed<ReadinessTrend>(() => {
    const delta = this.readinessDelta();
    if (delta === null) {
      return 'baseline';
    }
    if (delta > 0) {
      return 'improved';
    }
    if (delta < 0) {
      return 'declined';
    }
    return 'unchanged';
  });

  readonly trendVariant = computed<'success' | 'danger' | 'neutral' | 'info'>(() => {
    switch (this.trend()) {
      case 'improved':
        return 'success';
      case 'declined':
        return 'danger';
      case 'unchanged':
        return 'neutral';
      case 'baseline':
      default:
        return 'info';
    }
  });

  readonly trendLabel = computed<string>(() => {
    switch (this.trend()) {
      case 'improved':
        return 'READINESS IMPROVED';
      case 'declined':
        return 'READINESS DECLINED';
      case 'unchanged':
        return 'READINESS UNCHANGED';
      case 'baseline':
      default:
        return 'BASELINE ASSESSMENT';
    }
  });

  readonly trendGlyph = computed<string>(() => {
    switch (this.trend()) {
      case 'improved':
        return '[+]';
      case 'declined':
        return '[!]';
      case 'unchanged':
        return '[o]';
      case 'baseline':
      default:
        return '[i]';
    }
  });

  readonly deltaLabel = computed<string>(() => {
    const delta = this.readinessDelta();
    if (delta === null) {
      return 'NO PRIOR ASSESSMENT';
    }
    const points = Math.round(delta * 100);
    const sign = points > 0 ? '+' : '';
    return `${sign}${points} PTS VS PREVIOUS`;
  });

  readonly formattedCompletedAt = computed<string>(() => {
    const parsed = new Date(this.latest().completedAt);
    if (Number.isNaN(parsed.getTime())) {
      return this.latest().completedAt;
    }
    return parsed.toISOString().replace('T', ' ').slice(0, 16) + ' UTC';
  });
}
