import { Component, input, output } from '@angular/core';
import { Button } from 'primeng/button';

@Component({
  selector: 'app-empty-state',
  standalone: true,
  imports: [Button],
  template: `
    <div
      role="region"
      aria-label="Empty State"
      class="border border-surface-200 bg-surface-0 rounded-md p-8 sm:p-12 text-center flex flex-col items-center justify-center gap-3">
      <div class="w-10 h-10 rounded-sm bg-surface-100 border border-surface-200 flex items-center justify-center text-surface-500">
        <i [class]="icon()" class="text-base" aria-hidden="true"></i>
      </div>
      <div class="flex flex-col gap-1 items-center max-w-md">
        <h3 class="text-base font-bold text-surface-900 font-sans m-0">
          {{ title() }}
        </h3>
        <p class="text-xs sm:text-sm text-surface-600 font-sans leading-relaxed m-0">
          {{ description() }}
        </p>
      </div>
      <div class="pt-2 flex items-center justify-center gap-2">
        <ng-content select="[action]"></ng-content>
        @if (actionLabel()) {
          <p-button
            [label]="actionLabel()!"
            severity="primary"
            size="small"
            styleClass="rounded-sm font-sans"
            (onClick)="actionClick.emit()">
          </p-button>
        }
      </div>
    </div>
  `
})
export class EmptyStateComponent {
  readonly title = input.required<string>();
  readonly description = input.required<string>();
  readonly icon = input<string>('pi pi-inbox');
  readonly actionLabel = input<string>();

  readonly actionClick = output<void>();
}
