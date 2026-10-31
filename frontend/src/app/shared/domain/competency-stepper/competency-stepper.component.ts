import { Component, computed, input } from '@angular/core';
import {
  COMPETENCY_LEVEL_METADATA,
  CompetencyLevel,
  ObservedLevel,
  TargetLevel
} from '../competency.types';

export type StepperSegmentState =
  | 'achieved'
  | 'gap'
  | 'unreached'
  | 'unassessed-track'
  | 'unassessed-target';

export interface StepperSegment {
  readonly index: number;
  readonly state: StepperSegmentState;
  readonly isTarget: boolean;
}

@Component({
  selector: 'app-competency-stepper',
  standalone: true,
  template: `
    <div
      class="inline-flex items-center gap-1 select-none"
      [attr.role]="isAssessed() ? 'meter' : 'img'"
      [attr.aria-valuemin]="isAssessed() ? 1 : null"
      [attr.aria-valuemax]="isAssessed() ? 5 : null"
      [attr.aria-valuenow]="isAssessed() ? observedLevel() : null"
      [attr.aria-valuetext]="isAssessed() ? assessedAriaValueText() : null"
      [attr.aria-label]="!isAssessed() ? unassessedAriaLabel() : null">
      @for (segment of segments(); track segment.index) {
        <div
          class="w-5 h-2.5 rounded-xs transition-colors relative"
          [class.bg-surface-900]="segment.state === 'achieved'"
          [class.border]="true"
          [class.border-surface-900]="segment.state === 'achieved'"
          [class.bg-surface-0]="segment.state === 'gap'"
          [class.border-dashed]="segment.state === 'gap'"
          [class.border-surface-400]="segment.state === 'gap'"
          [class.bg-surface-50]="segment.state === 'unassessed-track'"
          [class.border-surface-200]="segment.state === 'unassessed-track' || segment.state === 'unreached'"
          [class.bg-surface-100]="segment.state === 'unreached' || segment.state === 'unassessed-target'"
          [class.border-surface-400]="segment.state === 'unassessed-target'"
          [attr.data-index]="segment.index"
          [attr.data-state]="segment.state">
          @if (segment.isTarget && !isAssessed()) {
            <span
              class="absolute -top-1 left-1/2 -translate-x-1/2 w-1 h-1 bg-surface-500 rounded-full pointer-events-none"
              aria-hidden="true"></span>
          }
        </div>
      }
    </div>
  `
})
export class CompetencyStepperComponent {
  readonly observedLevel = input.required<ObservedLevel>();
  readonly targetLevel = input.required<TargetLevel>();

  readonly isAssessed = computed<boolean>(() => {
    return this.observedLevel() !== null && this.observedLevel() !== undefined;
  });

  readonly segments = computed<StepperSegment[]>(() => {
    const observed = this.observedLevel();
    const target = this.targetLevel();

    return [1, 2, 3, 4, 5].map((index) => {
      const isTarget = index === target;

      if (observed === null || observed === undefined) {
        let state: StepperSegmentState = 'unreached';
        if (index < target) {
          state = 'unassessed-track';
        } else if (index === target) {
          state = 'unassessed-target';
        }
        return { index, state, isTarget };
      }

      let state: StepperSegmentState;
      if (index <= observed) {
        state = 'achieved';
      } else if (index <= target) {
        state = 'gap';
      } else {
        state = 'unreached';
      }

      return { index, state, isTarget };
    });
  });

  readonly assessedAriaValueText = computed<string>(() => {
    const observed = this.observedLevel();
    const target = this.targetLevel();
    if (observed === null || observed === undefined) return '';

    const delta = observed - target;
    const sign = delta > 0 ? '+' : '';
    const unit = Math.abs(delta) === 1 ? 'level' : 'levels';

    return `Observed Level ${observed} of 5, Target Level ${target} of 5, Delta ${sign}${delta} ${unit}`;
  });

  readonly unassessedAriaLabel = computed<string>(() => {
    const target = this.targetLevel();
    const targetMeta = COMPETENCY_LEVEL_METADATA[target as CompetencyLevel];
    const desc = targetMeta ? targetMeta.label : `Level ${target}`;

    return `Unassessed competency. Target requirement is Level ${target} (${desc}) of 5.`;
  });
}
