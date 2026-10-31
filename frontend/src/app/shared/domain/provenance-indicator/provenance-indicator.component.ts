import { Component, computed, input } from '@angular/core';
import {
  StatusIndicatorComponent,
  StatusIndicatorVariant
} from '../../ui/status-indicator/status-indicator.component';

export type RecommendationSource = 'ML_MODEL' | 'RULE_ENGINE';

export type ModelOperationalStatus = 'ONLINE' | 'DEGRADED' | 'FALLBACK';

@Component({
  selector: 'app-provenance-indicator',
  standalone: true,
  imports: [StatusIndicatorComponent],
  template: `
    <div
      class="inline-flex items-center gap-2 select-none text-xs flex-wrap"
      [attr.aria-label]="ariaLabel()">
      <app-status-indicator
        [variant]="sourceVariant()"
        [label]="sourceLabel()"
        [glyph]="sourceGlyph()"
        [showGlyph]="sourceGlyph() !== ''">
      </app-status-indicator>

      @if (modelStatus()) {
        <span class="inline-flex items-center px-1.5 py-0.5 rounded-xs border border-surface-200 bg-surface-50 text-surface-600 font-mono font-medium text-xs">
          Status: {{ modelStatus() }}
        </span>
      }

      @if (!compact() && source() === 'RULE_ENGINE') {
        <span class="text-surface-500 font-mono text-xs hidden sm:inline">
          (Validated prerequisite DAG ordering)
        </span>
      }
    </div>
  `
})
export class ProvenanceIndicatorComponent {
  readonly source = input<RecommendationSource | null>(null);
  readonly modelStatus = input<string | null>(null);
  readonly compact = input<boolean>(false);

  readonly sourceLabel = computed<string>(() => {
    switch (this.source()) {
      case 'ML_MODEL':
        return 'ML Recommendation Engine';
      case 'RULE_ENGINE':
        return 'Deterministic Rule Engine';
      case null:
      default:
        return 'Curriculum Roadmap';
    }
  });

  readonly sourceVariant = computed<StatusIndicatorVariant>(() => {
    switch (this.source()) {
      case 'ML_MODEL':
        return 'info';
      case 'RULE_ENGINE':
      case null:
      default:
        return 'neutral';
    }
  });

  readonly sourceGlyph = computed<string>(() => {
    switch (this.source()) {
      case 'ML_MODEL':
        return '[i]';
      case 'RULE_ENGINE':
      case null:
      default:
        return '';
    }
  });

  readonly ariaLabel = computed<string>(() => {
    const src = this.sourceLabel();
    const status = this.modelStatus();
    return `Recommendation Source: ${src}${status ? ', Status: ' + status : ''}`;
  });
}
