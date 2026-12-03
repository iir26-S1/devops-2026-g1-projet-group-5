import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { DashboardAssessmentSummary } from '../learner-dashboard.models';

@Component({
  selector: 'app-dashboard-assessment-history',
  standalone: true,
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section aria-labelledby="assessment-history-heading" class="flex flex-col gap-4">
      <div class="flex items-baseline justify-between gap-2 flex-wrap">
        <h2
          id="assessment-history-heading"
          class="m-0 text-lg font-semibold tracking-tight text-surface-900 font-sans">
          Assessment history
        </h2>
        <span class="text-xs font-mono text-surface-500">
          {{ totalCount() }} completed · showing {{ rows().length }} most recent
        </span>
      </div>

      <div class="relative overflow-x-auto border-y border-surface-200">
        <table class="w-full min-w-[640px] border-collapse text-left">
          <caption class="sr-only">
            Completed diagnostic assessments with readiness, score, and gap counts
          </caption>
          <thead>
            <tr class="bg-surface-100">
              <th
                scope="col"
                class="border-b border-surface-200 px-4 py-2 text-[11px] font-mono font-medium uppercase tracking-wide text-surface-600">
                Completed
              </th>
              <th
                scope="col"
                class="border-b border-surface-200 px-4 py-2 text-[11px] font-mono font-medium uppercase tracking-wide text-surface-600">
                Profession
              </th>
              <th
                scope="col"
                class="border-b border-surface-200 px-4 py-2 text-right text-[11px] font-mono font-medium uppercase tracking-wide text-surface-600">
                Readiness
              </th>
              <th
                scope="col"
                class="border-b border-surface-200 px-4 py-2 text-right text-[11px] font-mono font-medium uppercase tracking-wide text-surface-600">
                Score
              </th>
              <th
                scope="col"
                class="border-b border-surface-200 px-4 py-2 text-right text-[11px] font-mono font-medium uppercase tracking-wide text-surface-600">
                Critical
              </th>
              <th
                scope="col"
                class="border-b border-surface-200 px-4 py-2 text-right text-[11px] font-mono font-medium uppercase tracking-wide text-surface-600">
                Moderate
              </th>
              <th
                scope="col"
                class="border-b border-surface-200 px-4 py-2 text-right text-[11px] font-mono font-medium uppercase tracking-wide text-surface-600">
                Met
              </th>
              <th scope="col" class="border-b border-surface-200 px-4 py-2">
                <span class="sr-only">Open report</span>
              </th>
            </tr>
          </thead>
          <tbody>
            @for (row of rows(); track row.assessmentId) {
              <tr class="bg-surface-0 hover:bg-surface-50 transition-colors">
                <td class="border-b border-surface-200 px-4 py-3 font-mono text-xs text-surface-600">
                  {{ formatDate(row.completedAt) }}
                </td>
                <td class="border-b border-surface-200 px-4 py-3 text-[13px] font-medium text-surface-900">
                  {{ row.targetJobTitle }}
                </td>
                <td class="border-b border-surface-200 px-4 py-3 text-right font-mono text-xs font-semibold text-surface-900">
                  {{ readinessPercent(row) }}%
                </td>
                <td class="border-b border-surface-200 px-4 py-3 text-right font-mono text-xs text-surface-700">
                  {{ scorePercent(row) }}%
                </td>
                <td class="border-b border-surface-200 px-4 py-3 text-right font-mono text-xs font-semibold text-red-600">
                  {{ row.criticalGapsCount }}
                </td>
                <td class="border-b border-surface-200 px-4 py-3 text-right font-mono text-xs font-semibold text-amber-700">
                  {{ row.moderateGapsCount }}
                </td>
                <td class="border-b border-surface-200 px-4 py-3 text-right font-mono text-xs font-semibold text-emerald-700">
                  {{ row.metBenchmarksCount }}
                </td>
                <td class="border-b border-surface-200 px-4 py-3 text-right">
                  <a
                    [routerLink]="['/assessments', row.assessmentId, 'results']"
                    class="inline-flex min-h-11 items-center font-mono text-xs font-semibold text-primary no-underline hover:underline">
                    Open
                  </a>
                </td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    </section>
  `,
})
export class DashboardAssessmentHistoryComponent {
  readonly assessments = input.required<readonly DashboardAssessmentSummary[]>();
  readonly totalCount = input.required<number>();

  readonly rows = computed<readonly DashboardAssessmentSummary[]>(() => this.assessments());

  readinessPercent(row: DashboardAssessmentSummary): number {
    return Math.round(row.overallReadinessIndex * 100);
  }

  scorePercent(row: DashboardAssessmentSummary): number {
    return Math.round(row.overallScorePercent);
  }

  formatDate(value: string): string {
    const parsed = new Date(value);
    if (Number.isNaN(parsed.getTime())) {
      return value;
    }
    return parsed.toISOString().slice(0, 10);
  }
}
