import { Component, computed, input } from '@angular/core';
import {
  StatusIndicatorComponent,
  StatusIndicatorVariant
} from '../../ui/status-indicator/status-indicator.component';
import {
  GapSeverity,
  ObservedLevel,
  TargetLevel
} from '../competency.types';

export type SkillGapDisplayMode = 'full' | 'tag-only' | 'delta-only';

@Component({
  selector: 'app-skill-gap-indicator',
  standalone: true,
  imports: [StatusIndicatorComponent],
  template: `
    <div
      class="inline-flex items-center gap-2 select-none"
      [attr.aria-label]="ariaLabel()">
      @if (displayMode() === 'full' || displayMode() === 'delta-only') {
        <span
          class="font-mono text-xs font-semibold text-surface-700"
          [attr.data-testid]="'gap-delta'">
          {{ deltaFormatted() }}
        </span>
      }
      @if (displayMode() === 'full' || displayMode() === 'tag-only') {
        <app-status-indicator
          [variant]="genericVariant()"
          [label]="statusLabel()"
          [glyph]="glyph()"
          [showGlyph]="glyph() !== ''">
        </app-status-indicator>
      }
    </div>
  `
})
export class SkillGapIndicatorComponent {
  readonly observedLevel = input.required<ObservedLevel>();
  readonly targetLevel = input.required<TargetLevel>();
  readonly displayMode = input<SkillGapDisplayMode>('full');

  readonly isAssessed = computed<boolean>(() => {
    return this.observedLevel() !== null && this.observedLevel() !== undefined;
  });

  readonly rawDelta = computed<number | null>(() => {
    const observed = this.observedLevel();
    const target = this.targetLevel();

    if (observed === null || observed === undefined) {
      return null;
    }

    return observed - target;
  });

  readonly severity = computed<GapSeverity>(() => {
    const delta = this.rawDelta();

    if (delta === null) {
      return 'unassessed';
    }

    if (delta <= -2) {
      return 'critical';
    }

    if (delta === -1) {
      return 'moderate';
    }

    return 'ready';
  });

  readonly genericVariant = computed<StatusIndicatorVariant>(() => {
    switch (this.severity()) {
      case 'critical':
        return 'danger';
      case 'moderate':
        return 'warning';
      case 'ready':
        return 'success';
      case 'unassessed':
      default:
        return 'neutral';
    }
  });

  readonly statusLabel = computed<string>(() => {
    switch (this.severity()) {
      case 'critical':
        return 'CRITICAL GAP';
      case 'moderate':
        return 'MODERATE GAP';
      case 'ready':
        return 'ROLE READY';
      case 'unassessed':
      default:
        return 'UNASSESSED';
    }
  });

  readonly glyph = computed<string>(() => {
    switch (this.severity()) {
      case 'critical':
        return '[!]';
      case 'moderate':
        return '[-]';
      case 'ready':
        return '[o]';
      case 'unassessed':
      default:
        return '';
    }
  });

  readonly deltaFormatted = computed<string>(() => {
    const delta = this.rawDelta();

    if (delta === null) {
      return '—';
    }

    if (delta < 0) {
      const abs = Math.abs(delta);
      const unit = abs === 1 ? 'Level' : 'Levels';
      return `-${abs} ${unit}`;
    }

    if (delta === 0) {
      return '0 Levels';
    }

    const unit = delta === 1 ? 'Level' : 'Levels';
    return `+${delta} ${unit}`;
  });

  readonly ariaLabel = computed<string>(() => {
    if (!this.isAssessed()) {
      return 'Competency status: Unassessed';
    }

    return `${this.statusLabel()}: ${this.deltaFormatted()}`;
  });
}
