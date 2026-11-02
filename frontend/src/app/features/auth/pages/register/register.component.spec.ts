import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { provideRouter } from '@angular/router';
import { environment } from '../../../../../environments/environment';
import { RegisterComponent } from './register.component';

describe('RegisterComponent', () => {
  let fixture: ComponentFixture<RegisterComponent>;
  let component: RegisterComponent;
  let httpTesting: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [RegisterComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideNoopAnimations(),
        provideRouter([])
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(RegisterComponent);
    component = fixture.componentInstance;
    httpTesting = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('blocks submission when fields are invalid', async () => {
    await component.submit();

    expect(component.form.touched).toBeTrue();
    expect(component.fullNameError()).toBe('Enter your full name.');
    expect(component.emailError()).toBe('Enter your email address.');
  });

  it('blocks submission when passwords do not match', async () => {
    component.form.setValue({
      fullName: 'Candidate User',
      email: 'candidate@engineering.org',
      password: 'secure-password',
      confirmPassword: 'different-password'
    });
    component.form.controls.confirmPassword.markAsTouched();

    await component.submit();

    expect(component.confirmationError()).toBe('Passwords do not match.');
  });

  it('submits contract fields and renders a neutral confirmation', async () => {
    component.form.setValue({
      fullName: ' Candidate User ',
      email: ' Candidate@Engineering.org ',
      password: 'secure-password',
      confirmPassword: 'secure-password'
    });

    const submission = component.submit();
    const request = httpTesting.expectOne(`${environment.apiUrl}/auth/register`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      fullName: 'Candidate User',
      email: 'Candidate@Engineering.org',
      password: 'secure-password'
    });
    request.flush(null, { status: 202, statusText: 'Accepted' });
    await submission;
    fixture.detectChanges();

    const content = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(component.registrationAccepted()).toBeTrue();
    expect(content).toContain('Request accepted');
    expect(content).toContain(
      "We've processed your registration request. For security reasons, we don't disclose whether an account already exists for this email address."
    );
    expect(content).toContain(
      'If this email address is eligible for registration, your learner account is ready. Otherwise, sign in using your existing account.'
    );
    expect(content).not.toContain('candidate@engineering.org');
  });

  it('links existing users to sign in', () => {
    const host = fixture.nativeElement as HTMLElement;
    const signInLink = host.querySelector<HTMLAnchorElement>('a[href="/login"]');

    expect(signInLink).not.toBeNull();
    expect(signInLink?.textContent?.trim()).toBe('Sign in');
  });

  it('shows an actionable server validation message', async () => {
    component.form.setValue({
      fullName: 'Candidate User',
      email: 'candidate@engineering.org',
      password: 'secure-password',
      confirmPassword: 'secure-password'
    });

    const submission = component.submit();
    const request = httpTesting.expectOne(`${environment.apiUrl}/auth/register`);
    request.flush(
      {
        type: 'https://skillgap.io/problems/validation-error',
        title: 'Request validation failed',
        status: 400,
        detail: 'Check the registration details and try again.',
        instance: '/api/v1/auth/register'
      },
      { status: 400, statusText: 'Bad Request' }
    );
    await submission;

    expect(component.serverError()).toBe('Check the registration details and try again.');
    expect(component.registrationAccepted()).toBeFalse();
  });

  it('cancels an in-flight registration when destroyed', async () => {
    component.form.setValue({
      fullName: 'Candidate User',
      email: 'candidate@engineering.org',
      password: 'secure-password',
      confirmPassword: 'secure-password'
    });

    const submission = component.submit();
    const request = httpTesting.expectOne(`${environment.apiUrl}/auth/register`);

    fixture.destroy();
    await submission;

    expect(request.cancelled).toBeTrue();
    expect(component.registrationAccepted()).toBeFalse();
    expect(component.serverError()).toBeNull();
  });
});
