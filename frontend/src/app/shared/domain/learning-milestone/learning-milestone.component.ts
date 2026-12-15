import { Component, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { CompetencyLevel, ObservedLevel } from '../competency.types';
import { SkillLevelIndicatorComponent } from '../skill-level/skill-level-indicator.component';
import { SkillGapIndicatorComponent } from '../skill-gap/skill-gap-indicator.component';

export interface LearningResourceItem {
  readonly courseId: string;
  readonly title: string;
  readonly provider: string;
  readonly url: string;
  readonly difficulty: 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED';
  readonly access?: 'FREE' | 'OPEN_ACCESS' | 'PAID' | 'SUBSCRIPTION';
  readonly durationHours?: number;
  readonly completed: boolean;
}

export interface LearningMilestoneData {
  readonly competencyId: number;
  readonly competencyName: string;
  readonly targetLevel: CompetencyLevel;
  readonly observedLevel?: ObservedLevel;
  readonly prerequisiteFor?: readonly string[];
  readonly resources: readonly LearningResourceItem[];
  readonly step?: number;
  readonly resourceId?: number;
}

@Component({
  selector: 'app-learning-milestone',
  standalone: true,
  imports: [CommonModule, SkillLevelIndicatorComponent, SkillGapIndicatorComponent],
  template: `
    <article
      class="border border-surface-200 bg-surface-0 rounded-sm p-4 flex flex-col gap-3 text-xs select-none">
      <!-- Milestone Header -->
      <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2 pb-3 border-b border-surface-200">
        <div class="flex flex-col gap-1">
          <div class="flex flex-wrap items-baseline gap-2">
            @if (milestone().step !== undefined) {
              <span class="font-mono text-xs font-semibold text-surface-500">
                STEP {{ milestone().step }}
              </span>
            }
            <h3 class="text-sm font-semibold text-surface-900 leading-tight m-0">
              {{ milestone().competencyName }}
            </h3>
          </div>
          @if (milestone().prerequisiteFor && milestone().prerequisiteFor!.length > 0) {
            <div class="flex items-center gap-1.5 flex-wrap">
              <span class="text-surface-500 font-mono text-xs">Prerequisite for:</span>
              @for (prereq of milestone().prerequisiteFor!; track prereq) {
                <span class="inline-flex items-center px-1.5 py-0.5 rounded-xs border border-surface-200 bg-surface-50 text-surface-600 font-mono text-xs">
                  {{ prereq }}
                </span>
              }
            </div>
          }
        </div>

        <!-- Capability Target / Gap Indicator -->
        <div class="flex items-center gap-2 shrink-0">
          @if (milestone().observedLevel !== undefined && milestone().observedLevel !== null) {
            <app-skill-gap-indicator
              [observedLevel]="milestone().observedLevel!"
              [targetLevel]="milestone().targetLevel"
              displayMode="full">
            </app-skill-gap-indicator>
          } @else {
            <app-skill-level-indicator
              [level]="milestone().targetLevel"
              variant="target"
              [showDescriptor]="true">
            </app-skill-level-indicator>
          }
        </div>
      </div>

      <!-- Recommended Resources List -->
      <div class="flex flex-col gap-2">
        <span class="text-xs font-mono font-semibold text-surface-600 uppercase tracking-wider">
          Curated Learning Modules
        </span>

        @if (milestone().resources.length === 0) {
          <p class="text-surface-500 font-sans italic py-2">No learning resources configured for this milestone.</p>
        } @else {
          <ul class="flex flex-col gap-2 list-none p-0 m-0">
            @for (resource of milestone().resources; track resource.courseId) {
              <li
                class="flex flex-col sm:flex-row sm:items-center justify-between gap-2.5 p-2.5 rounded-xs border border-surface-200 bg-surface-50/50 hover:bg-surface-50 transition-colors">
                <div class="flex items-start gap-2.5 min-w-0">
                  <!-- Scoped Checkbox -->
                  <input
                    type="checkbox"
                    [id]="getResourceCheckboxId(resource.courseId)"
                    [checked]="resource.completed"
                    [disabled]="disabled()"
                    (change)="onToggle(resource.courseId, $event)"
                    [attr.aria-label]="'Mark ' + resource.title + ' from ' + resource.provider + ' as completed'"
                    class="mt-0.5 shrink-0 rounded-xs border-surface-300 text-primary focus:ring-1 focus:ring-primary cursor-pointer" />

                  <div class="flex flex-col gap-0.5 min-w-0">
                    <label
                      [for]="getResourceCheckboxId(resource.courseId)"
                      class="font-semibold text-surface-900 cursor-pointer leading-snug break-words"
                      [class.line-through]="resource.completed"
                      [class.text-surface-500]="resource.completed">
                      {{ resource.title }}
                    </label>
                    <span class="text-surface-600 font-mono text-xs">
                      Provider: {{ resource.provider }}
                    </span>
                  </div>
                </div>

                <!-- Metadata Badges & External Link -->
                <div class="flex items-center gap-2 flex-wrap pl-6 sm:pl-0 pt-0.5 sm:pt-0">
                  <span class="inline-flex items-center px-1.5 py-0.5 rounded-xs border border-surface-200 bg-surface-50 text-surface-600 font-mono text-xs">
                    {{ resource.difficulty }}
                  </span>

                  @if (resource.durationHours !== undefined) {
                    <span class="inline-flex items-center px-1.5 py-0.5 rounded-xs border border-surface-200 bg-surface-50 text-surface-600 font-mono text-xs">
                      {{ resource.durationHours }}h est.
                    </span>
                  }

                  @if (resource.access) {
                    <span class="inline-flex items-center px-1.5 py-0.5 rounded-xs border border-surface-200 bg-surface-50 text-surface-600 font-mono text-xs">
                      {{ resource.access }}
                    </span>
                  }

                  <a
                    [href]="resource.url"
                    target="_blank"
                    rel="noopener noreferrer"
                    class="inline-flex items-center gap-1 text-primary hover:text-blue-700 font-medium ml-1 underline"
                    [attr.aria-label]="'Access ' + resource.title + ' from ' + resource.provider + ' (opens in a new tab)'">
                    <span>Access Module</span>
                    <i class="pi pi-external-link text-xs" aria-hidden="true"></i>
                    <span class="sr-only">(opens in a new tab)</span>
                  </a>
                </div>
              </li>
            }
          </ul>
        }
      </div>
    </article>
  `
})
export class LearningMilestoneComponent {
  readonly milestone = input.required<LearningMilestoneData>();
  readonly disabled = input(false);
  readonly resourceToggle = output<{ courseId: string; completed: boolean }>();

  getResourceCheckboxId(courseId: string): string {
    return `milestone-${this.milestone().competencyId}-resource-${courseId}`;
  }

  onToggle(courseId: string, event: Event): void {
    const inputEl = event.target as HTMLInputElement;
    const completed = inputEl.checked;
    inputEl.checked = !completed;
    this.resourceToggle.emit({
      courseId,
      completed
    });
  }
}
