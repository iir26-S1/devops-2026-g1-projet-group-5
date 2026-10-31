import { Component, computed, input } from '@angular/core';

@Component({
  selector: 'app-assessment-progress',
  standalone: true,
  template: `
    <div class="flex flex-col gap-1.5 w-full select-none text-xs">
      @if (isEmpty()) {
        <div class="flex flex-col sm:flex-row sm:items-start sm:items-center sm:justify-between gap-1 text-surface-600 font-mono">
          <span class="font-medium text-surface-900">No questions</span>
          <div class="flex flex-col sm:flex-row sm:items-start sm:items-center gap-1 sm:gap-3">
            @if (competencyTopic()) {
              <span>Competency: {{ competencyTopic() }}</span>
            }
            @if (resolvedStatusText()) {
              <span class="text-surface-700 font-semibold">{{ resolvedStatusText() }}</span>
            }
          </div>
        </div>
      } @else {
        <div class="flex flex-col sm:flex-row sm:items-start sm:items-center sm:justify-between gap-1 text-surface-700">
          <span class="font-mono font-medium text-surface-900">{{ displayText() }}</span>
          <div class="flex flex-col sm:flex-row sm:items-start sm:items-center gap-1 sm:gap-3 text-surface-600 font-mono">
            @if (competencyTopic()) {
              <span>Competency: {{ competencyTopic() }}</span>
            }
            @if (resolvedStatusText()) {
              <span class="text-surface-700 font-semibold">{{ resolvedStatusText() }}</span>
            }
          </div>
        </div>

        @if (isDeterminate()) {
          <div
            role="progressbar"
            [attr.aria-valuenow]="clampedCurrentIndex()"
            [attr.aria-valuemin]="1"
            [attr.aria-valuemax]="totalQuestions()"
            [attr.aria-valuetext]="ariaValueText()"
            class="h-1.5 w-full bg-surface-100 rounded-xs overflow-hidden mt-0.5">
            <div
              class="h-full bg-primary transition-all duration-300"
              [style.width.%]="progressPercent()"></div>
          </div>
        } @else {
          <div
            role="progressbar"
            [attr.aria-valuetext]="ariaValueText()"
            class="h-1.5 w-full bg-surface-100 rounded-xs overflow-hidden mt-0.5">
            <div class="h-full bg-primary w-1/3 animate-pulse"></div>
          </div>
        }
      }
    </div>
  `
})
export class AssessmentProgressComponent {
  readonly currentIndex = input<number | null>(null);
  readonly totalQuestions = input<number | null>(null);
  readonly competencyTopic = input<string | null>(null);
  readonly statusText = input<string | null>(null);

  readonly isEmpty = computed<boolean>(() => {
    return this.totalQuestions() === 0;
  });

  readonly isDeterminate = computed<boolean>(() => {
    const total = this.totalQuestions();
    const current = this.currentIndex();
    return !this.isEmpty() && total !== null && total > 0 && current !== null && current > 0;
  });

  readonly clampedCurrentIndex = computed<number>(() => {
    const current = this.currentIndex() ?? 1;
    const total = this.totalQuestions();

    if (current <= 0) return 1;
    if (total !== null && current > total) return total;
    return current;
  });

  readonly progressPercent = computed<number>(() => {
    if (!this.isDeterminate()) return 0;
    const current = this.clampedCurrentIndex();
    const total = this.totalQuestions()!;
    return Math.min(100, Math.max(0, (current / total) * 100));
  });

  readonly resolvedStatusText = computed<string | null>(() => {
    if (this.statusText() !== null) {
      return this.statusText();
    }
    if (this.isEmpty()) {
      return null;
    }
    if (this.isDeterminate()) {
      return `${Math.round(this.progressPercent())}% Progress`;
    }
    return null;
  });

  readonly displayText = computed<string>(() => {
    if (this.isEmpty()) return 'No questions';

    const current = this.currentIndex();
    const total = this.totalQuestions();

    if (current === null || current <= 0) {
      return 'Loading session...';
    }

    if (total !== null) {
      if (current > total) {
        return `Question ${total} of ${total} (Complete)`;
      }
      return `Question ${current} of ${total}`;
    }

    return `Question ${current}`;
  });

  readonly ariaValueText = computed<string>(() => {
    const topic = this.competencyTopic();
    const topicSuffix = topic ? `, Competency: ${topic}` : '';

    if (this.isEmpty()) {
      return 'No questions in session';
    }

    if (this.isDeterminate()) {
      return `${this.displayText()}${topicSuffix}`;
    }

    const current = this.currentIndex();
    if (current === null || current <= 0) {
      return `Loading session${topicSuffix}`;
    }

    return `Question ${current}${topicSuffix}`;
  });
}
