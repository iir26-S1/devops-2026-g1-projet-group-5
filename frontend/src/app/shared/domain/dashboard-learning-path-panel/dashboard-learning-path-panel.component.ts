import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Button } from 'primeng/button';
import { DashboardLearningPathSummary } from '../../learner-dashboard.models';
import { StatusIndicatorComponent } from '../../ui/status-indicator/status-indicator.component';

@Component({
  selector: 'app-dashboard-learning-path-panel',
  standalone: true,
  imports: [RouterLink, Button, StatusIndicatorComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section aria-labelledby="learning-path-heading" class="flex flex-col gap-4">
      <div class="flex items-baseline justify-between gap-2 flex-wrap">
        <h2
          id="learning-path-heading"
          class="m-0 text-lg font-semibold tracking-tight text-surface-900 font-sans">
          Learning path
        </h2>
        <app-status-indicator
          [variant]="availabilityVariant()"
          [label]="availabilityLabel()"
          [glyph]="availabilityGlyph()">
        </app-status-indicator>
      </div>

      <div class="border border-surface-200 bg-surface-0 rounded-sm p-5 sm:p-6 flex flex-col gap-4">
        <p class="m-0 text-[13px] sm:text-sm text-surface-600 font-sans leading-relaxed max-w-3xl">
          {{ path().statusDetail }}
        </p>

        <dl class="m-0 grid grid-cols-2 gap-x-6 gap-y-3 sm:grid-cols-3">
          <div class="flex flex-col gap-0.5">
            <dt class="text-[11px] font-mono font-medium uppercase tracking-wide text-surface-500">
              Completion
            </dt>
            <dd class="m-0 font-mono text-base font-semibold text-surface-900">
              {{ completionLabel() }}
            </dd>
          </div>
          <div class="flex flex-col gap-0.5">
            <dt class="text-[11px] font-mono font-medium uppercase tracking-wide text-surface-500">
              Modules completed
            </dt>
            <dd class="m-0 font-mono text-base font-semibold text-surface-900">
              {{ path().completedModulesCount }} / {{ path().totalModulesCount }}
            </dd>
          </div>
          <div class="flex flex-col gap-0.5">
            <dt class="text-[11px] font-mono font-medium uppercase tracking-wide text-surface-500">
              Active modules
            </dt>
            <dd class="m-0 font-mono text-base font-semibold text-surface-900">
              {{ path().activeModules.length }}
            </dd>
          </div>
        </dl>

        @if (path().activeModules.length > 0) {
          <ul class="m-0 flex list-none flex-col gap-0 divide-y divide-surface-200 border-t border-surface-200 p-0">
            @for (module of path().activeModules; track module.moduleId) {
              <li class="flex flex-col gap-1 py-3 sm:flex-row sm:items-center sm:justify-between">
                <div class="flex flex-col gap-0.5 min-w-0">
                  <span class="text-[13px] font-semibold text-surface-900 font-sans">
                    {{ module.title }}
                  </span>
                  <span class="text-[11px] font-mono uppercase tracking-wide text-surface-500">
                    {{ module.skillName }} · {{ module.difficulty }}
                    @if (module.provider) {
                      · {{ module.provider }}
                    }
                  </span>
                </div>
                <app-status-indicator
                  [variant]="module.completed ? 'success' : 'neutral'"
                  [label]="module.completed ? 'COMPLETED' : 'IN PROGRESS'"
                  [glyph]="module.completed ? '[o]' : '[ ]'">
                </app-status-indicator>
              </li>
            }
          </ul>
        }

        @if (path().nextMilestones.length > 0) {
          <div class="flex flex-col gap-2 border-t border-surface-200 pt-4">
            <span class="text-[11px] font-mono font-medium uppercase tracking-wide text-surface-500">
              Next milestones
            </span>
            <ul class="m-0 flex list-none flex-col gap-2 p-0">
              @for (milestone of path().nextMilestones; track milestone.competencyId) {
                <li class="flex flex-col gap-1 sm:flex-row sm:items-center sm:justify-between">
                  <span class="text-[13px] font-medium text-surface-900 font-sans">
                    {{ milestone.competencyName }}
                  </span>
                  <span class="font-mono text-xs text-surface-600">
                    TARGET L{{ milestone.targetLevel }} ·
                    {{ milestone.completedResourcesCount }}/{{ milestone.totalResourcesCount }} RESOURCES
                  </span>
                </li>
              }
            </ul>
          </div>
        }

        <div class="flex items-center gap-3 flex-wrap border-t border-surface-200 pt-4">
          <a routerLink="/learning-path" class="no-underline">
            <p-button
              label="Open learning path"
              icon="pi pi-compass"
              severity="secondary"
              size="small"
              [outlined]="true"
              styleClass="min-h-11 rounded-sm font-sans">
            </p-button>
          </a>
        </div>
      </div>
    </section>
  `,
})
export class DashboardLearningPathPanelComponent {
  readonly path = input.required<DashboardLearningPathSummary>();

  readonly availabilityVariant = computed<'success' | 'warning'>(() =>
    this.path().availability === 'AVAILABLE' ? 'success' : 'warning'
  );

  readonly availabilityLabel = computed<string>(() =>
    this.path().availability === 'AVAILABLE' ? 'PATH AVAILABLE' : 'PATH PENDING'
  );

  readonly availabilityGlyph = computed<string>(() =>
    this.path().availability === 'AVAILABLE' ? '[o]' : '[-]'
  );

  readonly completionLabel = computed<string>(() => {
    const percent = this.path().completionPercent;
    return percent === null ? 'Not tracked' : `${percent}%`;
  });
}

