import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { Router, provideRouter } from '@angular/router';
import { environment } from '../../../../../environments/environment';
import { AuthResponse } from '../../data-access/auth.models';
import { AuthSessionService } from '../../data-access/auth-session.service';
import { LoginComponent } from './login.component';

const authResponse: AuthResponse = {
  token: 'signed-token',
  tokenType: 'Bearer',
  expiresInSeconds: 3600,
  user: {
    id: 42,
    email: 'candidate@engineering.org',
    fullName: 'Candidate User',
    role: 'LEARNER',
    targetJobId: null
  }
};

describe('LoginComponent', () => {
  let fixture: ComponentFixture<LoginComponent>;
  let component: LoginComponent;
  let httpTesting: HttpTestingController;
  let router: Router;

  beforeEach(async () => {
    sessionStorage.clear();
    await TestBed.configureTestingModule({
      imports: [LoginComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideNoopAnimations(),
        provideRouter([])
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(LoginComponent);
    component = fixture.componentInstance;
    httpTesting = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
    fixture.detectChanges();
  });

  afterEach(() => {
    httpTesting.verify();
    sessionStorage.clear();
  });

  it('blocks invalid credentials before submission', async () => {
    await component.submit();

    expect(component.emailError()).toBe('Enter your email address.');
    expect(component.passwordError()).toBe('Enter your password.');
  });

  it('starts a session and redirects to the dashboard after login', async () => {
    const navigate = spyOn(router, 'navigateByUrl').and.resolveTo(true);
    component.form.setValue({
      email: ' Candidate@Engineering.org ',
      password: 'secure-password'
    });

    const submission = component.submit();
    const request = httpTesting.expectOne(`${environment.apiUrl}/auth/login`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      email: 'Candidate@Engineering.org',
      password: 'secure-password'
    });
    request.flush(authResponse);
    await submission;

    expect(TestBed.inject(AuthSessionService).authenticated()).toBeTrue();
    expect(navigate).toHaveBeenCalledWith('/dashboard');
  });

  it('shows the same safe message for rejected credentials', async () => {
    component.form.setValue({
      email: 'candidate@engineering.org',
      password: 'wrong-password'
    });

    const submission = component.submit();
    const request = httpTesting.expectOne(`${environment.apiUrl}/auth/login`);
    request.flush(
      {
        type: 'https://skillgap.io/problems/authentication-failed',
        title: 'Authentication failed',
        status: 401,
        detail: 'The email address or password is incorrect.',
        instance: '/api/v1/auth/login'
      },
      { status: 401, statusText: 'Unauthorized' }
    );
    await submission;

    expect(component.authenticationError()).toBe(
      'The email address or password is incorrect.'
    );
    expect(TestBed.inject(AuthSessionService).authenticated()).toBeFalse();
  });

  it('cancels an in-flight login when destroyed', async () => {
    component.form.setValue({
      email: 'candidate@engineering.org',
      password: 'secure-password'
    });

    const submission = component.submit();
    const request = httpTesting.expectOne(`${environment.apiUrl}/auth/login`);
    fixture.destroy();
    await submission;

    expect(request.cancelled).toBeTrue();
    expect(TestBed.inject(AuthSessionService).authenticated()).toBeFalse();
  });
});
