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

      @if (modelVersion()) {
        <span class="inline-flex items-center px-1.5 py-0.5 rounded-xs border border-surface-200 bg-surface-50 text-surface-600 font-mono font-medium text-xs">
          Model: {{ modelVersion() }}
        </span>
      }

      @if (confidenceLabel(); as confidence) {
        <span class="inline-flex items-center px-1.5 py-0.5 rounded-xs border border-surface-200 bg-surface-50 text-surface-700 font-mono font-semibold text-xs">
          Confidence: {{ confidence }}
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
  readonly modelVersion = input<string | null>(null);
  readonly confidenceScore = input<number | null>(null);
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

  readonly confidenceLabel = computed<string | null>(() => {
    const score = this.confidenceScore();
    if (score === null || Number.isNaN(score) || score < 0 || score > 1) {
      return null;
    }
    return `${Math.round(score * 100)}%`;
  });

  readonly ariaLabel = computed<string>(() => {
    const parts = [`Recommendation Source: ${this.sourceLabel()}`];
    const status = this.modelStatus();
    if (status) {
      parts.push(`Status: ${status}`);
    }
    const version = this.modelVersion();
    if (version) {
      parts.push(`Model: ${version}`);
    }
    const confidence = this.confidenceLabel();
    if (confidence) {
      parts.push(`Confidence: ${confidence}`);
    }
    return parts.join(', ');
  });
}
