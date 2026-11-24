import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { ObservedLevel, TargetLevel } from '../competency.types';
import { CompetencyStepperComponent } from '../competency-stepper/competency-stepper.component';
import { SkillGapIndicatorComponent } from '../skill-gap/skill-gap-indicator.component';
import { SkillLevelIndicatorComponent } from '../skill-level/skill-level-indicator.component';

@Component({
  selector: 'app-competency-result-row',
  standalone: true,
  imports: [SkillLevelIndicatorComponent, CompetencyStepperComponent, SkillGapIndicatorComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <article class="py-5 flex flex-col gap-3">
      <div class="flex flex-col sm:flex-row sm:items-start justify-between gap-3">
        <div class="flex flex-col gap-1.5 min-w-0">
          <h3 class="text-[15px] font-semibold leading-snug text-surface-900 font-sans m-0">
            {{ skillName() }}
          </h3>
          <div class="flex items-center gap-2 flex-wrap">
            <app-skill-level-indicator
              [level]="observedLevel()"
              variant="observed">
            </app-skill-level-indicator>
            <span class="text-xs text-surface-300" aria-hidden="true">|</span>
            <app-skill-level-indicator
              [level]="targetLevel()"
              variant="target">
            </app-skill-level-indicator>
          </div>
        </div>

        <div class="shrink-0 self-start">
          <app-skill-gap-indicator
            [observedLevel]="observedLevel()"
            [targetLevel]="targetLevel()"
            displayMode="full">
          </app-skill-gap-indicator>
        </div>
      </div>

      <app-competency-stepper
        [observedLevel]="observedLevel()"
        [targetLevel]="targetLevel()">
      </app-competency-stepper>

      @if (rationale(); as text) {
        <p class="text-[13px] sm:text-sm text-surface-600 font-sans leading-relaxed m-0 max-w-4xl">
          {{ text }}
        </p>
      }
    </article>
  `,
})
export class CompetencyResultRowComponent {
  readonly skillName = input.required<string>();
  readonly observedLevel = input.required<ObservedLevel>();
  readonly targetLevel = input.required<TargetLevel>();
  readonly rationale = input<string | null>(null);
}

