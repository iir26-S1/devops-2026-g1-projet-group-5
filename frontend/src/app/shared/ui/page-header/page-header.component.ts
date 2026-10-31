import { Component, input } from '@angular/core';

@Component({
  selector: 'app-page-header',
  standalone: true,
  template: `
    <header class="flex flex-col gap-2 pb-5 border-b border-surface-200 mb-6">
      @if (eyebrow()) {
        <span class="text-xs font-mono font-semibold uppercase tracking-wider text-primary">
          {{ eyebrow() }}
        </span>
      }
      <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div class="flex flex-col gap-1">
          <h1 class="text-2xl sm:text-3xl font-bold text-surface-900 tracking-tight font-sans m-0">
            {{ title() }}
          </h1>
          @if (description()) {
            <p class="text-sm sm:text-base text-surface-600 font-sans leading-relaxed m-0 max-w-3xl">
              {{ description() }}
            </p>
          }
        </div>
        <div class="flex items-center gap-2 self-start sm:self-auto shrink-0">
          <ng-content select="[actions]"></ng-content>
        </div>
      </div>
      <div class="flex items-center gap-2">
        <ng-content select="[metadata]"></ng-content>
      </div>
    </header>
  `
})
export class PageHeaderComponent {
  readonly title = input.required<string>();
  readonly description = input<string>();
  readonly eyebrow = input<string>();
}
