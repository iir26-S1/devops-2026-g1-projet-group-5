import { Component, input, output } from '@angular/core';

export type AssessmentCompetencyState = 'NOT_STARTED' | 'IN_PROGRESS' | 'COMPLETED';

export interface AssessmentCompetencyStep {
  readonly skillId: number;
  readonly skillName: string;
  readonly state: AssessmentCompetencyState;
  readonly answeredQuestionCount: number;
  readonly questionCount: number;
}

@Component({
  selector: 'app-assessment-competency-stepper',
  standalone: true,
  template: `
    <nav aria-label="Assessment competency progress">
      <ol class="m-0 flex list-none flex-col gap-2 p-0 sm:flex-row sm:flex-wrap">
        @for (step of steps(); track step.skillId) {
          <li>
            <button
              type="button"
              class="flex min-h-11 w-full items-center justify-between gap-3 border border-surface-200 bg-surface-0 px-3 py-2 text-left text-sm text-surface-700 transition-colors hover:border-surface-300 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-2 sm:w-auto"
              [class.border-primary]="activeSkillId() === step.skillId"
              [class.text-surface-900]="activeSkillId() === step.skillId"
              [attr.aria-current]="activeSkillId() === step.skillId ? 'step' : null"
              [attr.aria-label]="stepLabel(step)"
              (click)="select.emit(step.skillId)">
              <span class="flex items-center gap-2">
                @if (step.state === 'COMPLETED') {
                  <i class="pi pi-check text-emerald-700" aria-hidden="true"></i>
                } @else if (step.state === 'IN_PROGRESS') {
                  <i class="pi pi-circle-fill text-primary" aria-hidden="true"></i>
                } @else {
                  <i class="pi pi-circle text-surface-500" aria-hidden="true"></i>
                }
                <span class="font-medium">{{ step.skillName }}</span>
              </span>
              <span
                class="font-mono text-xs"
                [class.text-emerald-700]="step.state === 'COMPLETED'"
                [class.text-primary]="step.state === 'IN_PROGRESS'"
                [class.text-surface-500]="step.state === 'NOT_STARTED'">
                {{ step.answeredQuestionCount }}/{{ step.questionCount }}
              </span>
            </button>
          </li>
        }
      </ol>
    </nav>
  `
})
export class AssessmentCompetencyStepperComponent {
  readonly steps = input.required<readonly AssessmentCompetencyStep[]>();
  readonly activeSkillId = input<number | null>(null);
  readonly select = output<number>();

  stepLabel(step: AssessmentCompetencyStep): string {
    const state = step.state.replace('_', ' ').toLowerCase();
    return `${step.skillName}: ${state}, ${step.answeredQuestionCount} of ${step.questionCount} questions answered`;
  }
}
