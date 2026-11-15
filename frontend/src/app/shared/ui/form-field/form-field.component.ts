import {
  AfterContentChecked,
  Component,
  ElementRef,
  computed,
  inject,
  input
} from '@angular/core';

@Component({
  selector: 'app-form-field',
  standalone: true,
  template: `
    <div class="flex flex-col gap-1.5 w-full">
      @if (label()) {
        <label
          [attr.for]="forId()"
          class="text-xs font-semibold text-surface-900 font-sans flex items-center gap-1 select-none">
          <span>{{ label() }}</span>
          @if (required()) {
            <span class="text-red-600 font-bold" aria-hidden="true">*</span>
          }
        </label>
      }

      <div class="relative w-full">
        <ng-content></ng-content>
      </div>

      @if (error()) {
        <span
          [attr.id]="errorId()"
          role="alert"
          class="text-xs font-mono text-red-600 flex items-center gap-1 leading-snug">
          <span aria-hidden="true" class="font-bold">[!]</span>
          <span>{{ error() }}</span>
        </span>
      } @else if (hint()) {
        <span
          [attr.id]="hintId()"
          class="text-xs font-sans text-surface-500 leading-snug">
          {{ hint() }}
        </span>
      }
    </div>
  `
})
export class FormFieldComponent implements AfterContentChecked {
  private readonly elementRef = inject(ElementRef);

  readonly label = input<string>();
  readonly forId = input<string>();
  readonly required = input<boolean>(false);
  readonly hint = input<string>();
  readonly error = input<string>();

  readonly errorId = computed<string | undefined>(() => {
    return this.forId() ? `${this.forId()}-error` : undefined;
  });

  readonly hintId = computed<string | undefined>(() => {
    return this.forId() ? `${this.forId()}-hint` : undefined;
  });

  readonly describedById = computed<string | undefined>(() => {
    if (this.error()) {
      return this.errorId();
    }
    if (this.hint()) {
      return this.hintId();
    }
    return undefined;
  });

  ngAfterContentChecked(): void {
    this.syncControlAria();
  }

  private syncControlAria(): void {
    const host = this.elementRef.nativeElement as HTMLElement;
    const control = Array.from(host.querySelectorAll<HTMLElement>('[id]')).find(element => element.id === this.forId())
      ?? host.querySelector<HTMLElement>(
      'input, textarea, select, [pInputText], .p-inputtext, .p-component'
    );
    if (!control) return;

    const describedBy = this.describedById();
    if (describedBy) {
      control.setAttribute('aria-describedby', describedBy);
    } else {
      control.removeAttribute('aria-describedby');
    }

    if (this.error()) {
      control.setAttribute('aria-invalid', 'true');
    } else {
      control.removeAttribute('aria-invalid');
    }
  }
}
