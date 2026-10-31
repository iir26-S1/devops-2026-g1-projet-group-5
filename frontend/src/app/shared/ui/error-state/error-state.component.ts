import { Component, computed, input, output } from '@angular/core';
import { Button } from 'primeng/button';

@Component({
  selector: 'app-error-state',
  standalone: true,
  imports: [Button],
  template: `
    <div
      role="alert"
      aria-live="assertive"
      class="border border-red-200 bg-surface-0 rounded-sm p-5 sm:p-6 flex flex-col gap-3">
      <div class="flex items-center gap-2">
        <span class="font-mono font-bold text-red-600 text-xs sm:text-sm tracking-tight" aria-hidden="true">[!]</span>
        <h3 class="text-sm sm:text-base font-bold text-surface-900 font-sans m-0">
          {{ formattedTitle() }}
        </h3>
      </div>
      <p class="text-xs sm:text-sm text-surface-600 font-sans leading-relaxed m-0 max-w-2xl">
        {{ message() }}
      </p>
      @if (actionLabel()) {
        <div class="pt-2 flex items-center gap-2">
          <ng-content select="[action]"></ng-content>
          <p-button
            [label]="actionLabel()!"
            icon="pi pi-refresh"
            severity="secondary"
            size="small"
            styleClass="rounded-sm font-sans"
            (onClick)="retry.emit()">
          </p-button>
        </div>
      } @else {
        <div class="pt-1 flex items-center gap-2">
          <ng-content select="[action]"></ng-content>
        </div>
      }
    </div>
  `
})
export class ErrorStateComponent {
  readonly title = input.required<string>();
  readonly message = input.required<string>();
  readonly statusCode = input<number>();
  readonly actionLabel = input<string>();

  readonly retry = output<void>();

  readonly formattedTitle = computed<string>(() => {
    if (this.statusCode()) {
      return `Error ${this.statusCode()}: ${this.title()}`;
    }
    return this.title();
  });
}
