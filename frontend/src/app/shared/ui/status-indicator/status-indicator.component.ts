import { Component, computed, input } from '@angular/core';

export type StatusIndicatorVariant = 'danger' | 'warning' | 'success' | 'neutral' | 'info';

@Component({
  selector: 'app-status-indicator',
  standalone: true,
  template: `
    <span
      [attr.role]="dynamic() ? 'status' : null"
      [attr.aria-live]="dynamic() ? 'polite' : null"
      [attr.aria-label]="ariaLabel()"
      class="inline-flex items-center gap-1.5 px-2 py-0.5 rounded-xs border text-xs font-mono font-semibold transition-colors select-none"
      [class.border-red-200]="variant() === 'danger'"
      [class.text-red-600]="variant() === 'danger'"
      [class.border-amber-300]="variant() === 'warning'"
      [class.text-amber-700]="variant() === 'warning'"
      [class.border-emerald-300]="variant() === 'success'"
      [class.text-emerald-700]="variant() === 'success'"
      [class.border-blue-200]="variant() === 'info'"
      [class.text-primary]="variant() === 'info'"
      [class.bg-surface-0]="variant() !== 'neutral'"
      [class.border-surface-200]="variant() === 'neutral'"
      [class.bg-surface-50]="variant() === 'neutral'"
      [class.text-surface-600]="variant() === 'neutral'">
      @if (icon()) {
        <i [class]="icon()" class="text-xs shrink-0" aria-hidden="true"></i>
      } @else if (resolvedGlyph()) {
        <span class="tracking-tighter shrink-0 text-xs" aria-hidden="true">{{ resolvedGlyph() }}</span>
      }
      <span class="leading-none text-xs">{{ label() }}</span>
    </span>
  `
})
export class StatusIndicatorComponent {
  readonly variant = input<StatusIndicatorVariant>('neutral');
  readonly label = input.required<string>();
  readonly glyph = input<string>();
  readonly icon = input<string>();
  readonly showGlyph = input<boolean>(true);
  readonly dynamic = input<boolean>(false);

  readonly resolvedGlyph = computed<string>(() => {
    if (!this.showGlyph()) return '';
    if (this.glyph()) return this.glyph()!;
    switch (this.variant()) {
      case 'danger':
        return '[!]';
      case 'warning':
        return '[-]';
      case 'success':
        return '[o]';
      case 'info':
        return '[i]';
      case 'neutral':
      default:
        return '';
    }
  });

  readonly ariaLabel = computed<string>(() => {
    return `${this.variant()} status: ${this.label()}`;
  });
}
