import { Component, computed, input, output } from '@angular/core';
import {
  StatusIndicatorComponent,
  StatusIndicatorVariant
} from '../../ui/status-indicator/status-indicator.component';

export type AssessmentSaveState = 'idle' | 'saving' | 'saved' | 'failed';

@Component({
  selector: 'app-assessment-save-status',
  standalone: true,
  imports: [StatusIndicatorComponent],
  template: `
    <div
      class="inline-flex items-center gap-1.5 select-none text-xs"
      [attr.role]="isFailed() ? 'alert' : null">
      <app-status-indicator
        [variant]="resolvedVariant()"
        [label]="resolvedLabel()"
        [glyph]="resolvedGlyph()"
        [dynamic]="isDynamic()"
        [showGlyph]="resolvedGlyph() !== ''">
      </app-status-indicator>

      @if (isFailed() && allowRetry()) {
        <button
          type="button"
          (click)="retry.emit()"
          class="font-mono text-xs font-semibold text-red-600 hover:text-red-700 underline transition-colors cursor-pointer focus:outline-none focus:ring-1 focus:ring-red-500 rounded-xs px-1">
          Retry
        </button>
      }
    </div>
  `
})
export class AssessmentSaveStatusComponent {
  readonly status = input.required<AssessmentSaveState>();
  readonly lastSavedText = input<string | null>(null);
  readonly errorMessage = input<string>('Save failed');
  readonly allowRetry = input<boolean>(false);

  readonly retry = output<void>();

  readonly isFailed = computed<boolean>(() => {
    return this.status() === 'failed';
  });

  readonly isDynamic = computed<boolean>(() => {
    // Dynamic announcement is active on saving and saved states
    // Failed state uses outer role="alert" to avoid duplicate announcements
    return this.status() === 'saving' || this.status() === 'saved';
  });

  readonly resolvedVariant = computed<StatusIndicatorVariant>(() => {
    switch (this.status()) {
      case 'saving':
        return 'info';
      case 'saved':
        return 'success';
      case 'failed':
        return 'danger';
      case 'idle':
      default:
        return 'neutral';
    }
  });

  readonly resolvedGlyph = computed<string>(() => {
    switch (this.status()) {
      case 'saving':
        return '[~]';
      case 'saved':
        return '[o]';
      case 'failed':
        return '[!]';
      case 'idle':
      default:
        return '';
    }
  });

  readonly resolvedLabel = computed<string>(() => {
    switch (this.status()) {
      case 'saving':
        return 'Saving...';
      case 'saved':
        return this.lastSavedText() ? `Saved at ${this.lastSavedText()}` : 'Saved';
      case 'failed':
        return this.errorMessage();
      case 'idle':
      default:
        return 'Ready';
    }
  });
}
