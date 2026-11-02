import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  AbstractControl,
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
  Validators
} from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Button } from 'primeng/button';
import { InputText } from 'primeng/inputtext';
import { Password } from 'primeng/password';
import { firstValueFrom } from 'rxjs';
import { FormFieldComponent } from '../../../../shared/ui/form-field/form-field.component';
import { AuthApiService } from '../../data-access/auth-api.service';
import { ProblemDetail, RegisterRequest } from '../../data-access/auth.models';

type RegistrationForm = FormGroup<{
  fullName: FormControl<string>;
  email: FormControl<string>;
  password: FormControl<string>;
  confirmPassword: FormControl<string>;
}>;

const nonWhitespaceValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  const value = control.value;
  return typeof value === 'string' && value.trim().length > 0 ? null : { whitespace: true };
};

const trimmedEmailValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  const value = control.value;
  if (typeof value !== 'string') {
    return { email: true };
  }
  return Validators.email({ value: value.trim() } as AbstractControl);
};

const matchingPasswordsValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  const password = control.get('password')?.value;
  const confirmation = control.get('confirmPassword')?.value;
  return password === confirmation ? null : { passwordMismatch: true };
};

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, Button, InputText, Password, FormFieldComponent],
  templateUrl: './register.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class RegisterComponent {
  private readonly authApi = inject(AuthApiService);
  private readonly destroyRef = inject(DestroyRef);
  private destroyed = false;

  readonly submitting = signal(false);
  readonly registrationAccepted = signal(false);
  readonly serverError = signal<string | null>(null);

  readonly form: RegistrationForm = new FormGroup(
    {
      fullName: new FormControl('', {
        nonNullable: true,
        validators: [Validators.required, nonWhitespaceValidator, Validators.maxLength(120)]
      }),
      email: new FormControl('', {
        nonNullable: true,
        validators: [Validators.required, trimmedEmailValidator, Validators.maxLength(320)]
      }),
      password: new FormControl('', {
        nonNullable: true,
        validators: [Validators.required, Validators.minLength(8), Validators.maxLength(72)]
      }),
      confirmPassword: new FormControl('', {
        nonNullable: true,
        validators: [Validators.required]
      })
    },
    { validators: matchingPasswordsValidator }
  );

  constructor() {
    this.destroyRef.onDestroy(() => {
      this.destroyed = true;
    });
  }

  async submit(): Promise<void> {
    this.form.markAllAsTouched();
    this.form.updateValueAndValidity();
    if (this.form.invalid || this.submitting()) {
      return;
    }

    this.submitting.set(true);
    this.serverError.set(null);

    const request: RegisterRequest = {
      fullName: this.form.controls.fullName.value.trim(),
      email: this.form.controls.email.value.trim(),
      password: this.form.controls.password.value
    };

    try {
      await firstValueFrom(
        this.authApi.register(request).pipe(takeUntilDestroyed(this.destroyRef))
      );
      if (!this.destroyed) {
        this.registrationAccepted.set(true);
      }
    } catch (error: unknown) {
      if (!this.destroyed) {
        this.handleRegistrationError(error);
      }
    } finally {
      if (!this.destroyed) {
        this.submitting.set(false);
      }
    }
  }

  fullNameError(): string | undefined {
    const control = this.form.controls.fullName;
    if (!control.touched || control.valid) {
      return undefined;
    }
    if (control.hasError('required') || control.hasError('whitespace')) {
      return 'Enter your full name.';
    }
    return 'Full name must not exceed 120 characters.';
  }

  emailError(): string | undefined {
    const control = this.form.controls.email;
    if (!control.touched || control.valid) {
      return undefined;
    }
    if (control.hasError('required')) {
      return 'Enter your email address.';
    }
    if (control.hasError('maxlength')) {
      return 'Email must not exceed 320 characters.';
    }
    return 'Enter a valid email address.';
  }

  passwordError(): string | undefined {
    const control = this.form.controls.password;
    if (!control.touched || control.valid) {
      return undefined;
    }
    if (control.hasError('required')) {
      return 'Create a password.';
    }
    if (control.hasError('maxlength')) {
      return 'Password must not exceed 72 characters.';
    }
    return 'Use at least 8 characters.';
  }

  confirmationError(): string | undefined {
    const control = this.form.controls.confirmPassword;
    if (!control.touched) {
      return undefined;
    }
    if (control.hasError('required')) {
      return 'Confirm your password.';
    }
    if (this.form.hasError('passwordMismatch')) {
      return 'Passwords do not match.';
    }
    return undefined;
  }

  private handleRegistrationError(error: unknown): void {
    if (!(error instanceof HttpErrorResponse)) {
      this.serverError.set('Account creation failed. Please try again.');
      return;
    }

    const problem = this.asProblemDetail(error.error);
    this.serverError.set(
      problem?.detail ?? 'Account creation failed. Check your details and try again.'
    );
  }

  private asProblemDetail(value: unknown): ProblemDetail | null {
    if (
      typeof value === 'object' &&
      value !== null &&
      'detail' in value &&
      typeof value.detail === 'string' &&
      'status' in value &&
      typeof value.status === 'number'
    ) {
      return value as ProblemDetail;
    }
    return null;
  }
}
