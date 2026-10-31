import { Component, computed, input } from '@angular/core';
import { COMPETENCY_LEVEL_METADATA, CompetencyLevel, ObservedLevel } from '../competency.types';

export type SkillLevelVariant = 'observed' | 'target' | 'standalone';

@Component({
  selector: 'app-skill-level-indicator',
  standalone: true,
  template: `
    <span
      class="inline-flex items-center gap-1 text-xs select-none"
      [attr.aria-label]="ariaLabel()">
      @if (variant() === 'observed') {
        <span class="text-surface-600 font-sans">Observed:</span>
        @if (resolvedLevel() !== null) {
          <span class="font-mono font-semibold text-surface-900">{{ levelCode() }}</span>
          @if (showDescriptor() && descriptor()) {
            <span class="text-surface-600 font-sans">({{ descriptor() }})</span>
          }
        } @else {
          <span class="font-mono font-semibold text-surface-600">Unassessed</span>
        }
      } @else if (variant() === 'target') {
        <span class="text-surface-600 font-sans">Target:</span>
        <span class="font-mono font-semibold text-primary">{{ levelCode() }}</span>
        @if (showDescriptor() && descriptor()) {
          <span class="text-surface-600 font-sans">({{ descriptor() }})</span>
        }
      } @else {
        <span
          class="inline-flex items-center gap-1 px-1.5 py-0.5 rounded-xs border text-xs font-mono font-semibold"
          [class.bg-surface-0]="resolvedLevel() !== null"
          [class.border-surface-200]="true"
          [class.text-surface-800]="resolvedLevel() !== null"
          [class.bg-surface-50]="resolvedLevel() === null"
          [class.text-surface-600]="resolvedLevel() === null">
          @if (resolvedLevel() !== null) {
            <span>{{ levelCode() }}</span>
            @if (showDescriptor() && descriptor()) {
              <span class="font-sans font-normal text-surface-600">({{ descriptor() }})</span>
            }
          } @else {
            <span>Unassessed</span>
          }
        </span>
      }
    </span>
  `
})
export class SkillLevelIndicatorComponent {
  readonly level = input.required<ObservedLevel>();
  readonly variant = input<SkillLevelVariant>('standalone');
  readonly showDescriptor = input<boolean>(false);

  readonly resolvedLevel = computed<ObservedLevel>(() => {
    const lvl = this.level();
    const v = this.variant();

    if (v === 'target' && (lvl === null || lvl === undefined)) {
      throw new Error(
        'SkillLevelIndicatorComponent contract violation: variant="target" requires a valid CompetencyLevel (1 to 5). Target requirements cannot be null.'
      );
    }

    return lvl;
  });

  readonly levelCode = computed<string>(() => {
    const lvl = this.resolvedLevel();
    return lvl !== null ? `L${lvl}` : '';
  });

  readonly descriptor = computed<string>(() => {
    const lvl = this.resolvedLevel();
    if (lvl === null) return '';
    return COMPETENCY_LEVEL_METADATA[lvl as CompetencyLevel]?.label ?? '';
  });

  readonly ariaLabel = computed<string>(() => {
    const v = this.variant();
    const lvl = this.resolvedLevel();
    const desc = this.descriptor();

    if (lvl === null) {
      return `${v} Level: Unassessed`;
    }

    return `${v} Level ${lvl} (${desc})`;
  });
}
