import { Component, input } from '@angular/core';
import { ConfirmDialog } from 'primeng/confirmdialog';

/**
 * Global confirmation dialog host.
 *
 * Invariant: Mount this component exactly once in the root application shell (`app.component.html`).
 * Feature components and services must NOT mount additional instances; they inject
 * `ConfirmationService` from `primeng/api` to dispatch confirmation workflows.
 */
@Component({
  selector: 'app-confirm-dialog-host',
  standalone: true,
  imports: [ConfirmDialog],
  template: `
    <p-confirmdialog
      [key]="key()"
      styleClass="max-w-[520px] w-full rounded-lg border border-surface-200 bg-surface-0 shadow-lg font-sans"
      [closable]="true"
      [dismissableMask]="true">
    </p-confirmdialog>
  `
})
export class ConfirmDialogHostComponent {
  readonly key = input<string>();
}
