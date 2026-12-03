import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Button } from 'primeng/button';
import { SkillScore } from '../../assessment-results.models';
import { CompetencyResultRowComponent } from '../../competency-result-row/competency-result-row.component';
import { EmptyStateComponent } from '../../ui/empty-state/empty-state.component';

@Component({
  selector: 'app-dashboard-priority-skills',
  standalone: true,
  imports: [RouterLink, Button, CompetencyResultRowComponent, EmptyStateComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section aria-labelledby="priority-skills-heading" class="flex flex-col gap-4">
      <div class="flex items-baseline justify-between gap-2 flex-wrap">
        <h2
          id="priority-skills-heading"
          class="m-0 text-lg font-semibold tracking-tight text-surface-900 font-sans">
          Priority skill gaps
        </h2>
        <span class="text-xs font-mono text-surface-500">
          Ordered by deficit severity (L1 Novice to L5 Expert)
        </span>
      </div>

      @if (sortedSkills().length === 0) {
        <app-empty-state
          title="No Priority Gaps Detected"
          description="Every assessed competency meets or exceeds the target benchmark for this profession. Re-run an assessment after your next project to confirm the result."
          icon="pi pi-check-circle">
        </app-empty-state>
      } @else {
        <div class="border-y border-surface-200 divide-y divide-surface-200 bg-surface-0 px-4 sm:px-6 rounded-sm">
          @for (skill of sortedSkills(); track skill.skillId) {
            <app-competency-result-row
              [skillName]="skill.skillName"
              [observedLevel]="skill.currentLevel"
              [targetLevel]="skill.targetLevel"
              [rationale]="skill.rationale">
            </app-competency-result-row>
          }
        </div>
      }

      <div class="flex items-center gap-3 flex-wrap">
        <a routerLink="/learning-path" class="no-underline">
          <p-button
            label="View learning path"
            icon="pi pi-compass"
            severity="secondary"
            size="small"
            [outlined]="true"
            styleClass="min-h-11 rounded-sm font-sans">
          </p-button>
        </a>
      </div>
    </section>
  `,
})
export class DashboardPrioritySkillsComponent {
  readonly skills = input.required<readonly SkillScore[]>();

  readonly sortedSkills = computed<readonly SkillScore[]>(() =>
    [...this.skills()].sort((a, b) => {
      if (a.gap !== b.gap) {
        return a.gap - b.gap;
      }
      return a.skillName.localeCompare(b.skillName);
    })
  );
}
