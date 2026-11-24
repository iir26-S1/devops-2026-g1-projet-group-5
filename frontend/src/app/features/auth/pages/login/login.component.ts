import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Button } from 'primeng/button';
import { InputText } from 'primeng/inputtext';
import { Password } from 'primeng/password';
import { firstValueFrom } from 'rxjs';
import { FormFieldComponent } from '../../../../shared/ui/form-field/form-field.component';
import { resolvePostLoginRedirect } from '../../data-access/auth-navigation';
import { AuthSessionService } from '../../data-access/auth-session.service';
import { AuthApiService } from '../../data-access/auth-api.service';
import { LoginRequest } from '../../data-access/auth.models';
import { trimmedEmailValidator } from '../../data-access/auth-form.validators';

type LoginForm = FormGroup<{
  email: FormControl<string>;
  password: FormControl<string>;
}>;

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, Button, InputText, Password, FormFieldComponent],
  templateUrl: './login.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class LoginComponent {
  private readonly authApi = inject(AuthApiService);
  private readonly session = inject(AuthSessionService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private destroyed = false;

  readonly submitting = signal(false);
  readonly authenticationError = signal<string | null>(null);
  readonly sessionNotice = signal<string | null>(null);
  readonly form: LoginForm = new FormGroup({
    email: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, trimmedEmailValidator, Validators.maxLength(320)]
    }),
    password: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(72)]
    })
  });

  constructor() {
    if (this.route.snapshot.queryParamMap.get('reason') === 'session-invalidated') {
      this.sessionNotice.set('Your access permissions changed. Sign in again to continue.');
    }
    this.destroyRef.onDestroy(() => {
      this.destroyed = true;
    });
  }

  async submit(): Promise<void> {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.submitting()) {
      return;
    }

    this.submitting.set(true);
    this.authenticationError.set(null);
    const request: LoginRequest = {
      email: this.form.controls.email.value.trim(),
      password: this.form.controls.password.value
    };

    try {
      const response = await firstValueFrom(
        this.authApi.login(request).pipe(takeUntilDestroyed(this.destroyRef))
      );
      if (!this.destroyed) {
        this.session.start(response);
        const redirect = resolvePostLoginRedirect(
          this.route.snapshot.queryParamMap.get('redirect')
        );
        await this.router.navigateByUrl(redirect);
      }
    } catch (error: unknown) {
      if (!this.destroyed) {
        this.authenticationError.set(
          error instanceof HttpErrorResponse && error.status === 401
            ? 'The email address or password is incorrect.'
            : 'Sign in is temporarily unavailable. Please try again.'
        );
      }
    } finally {
      if (!this.destroyed) {
        this.submitting.set(false);
      }
    }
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
    if (control.hasError('maxlength')) {
      return 'Password must not exceed 72 characters.';
    }
    return 'Enter your password.';
  }
}
