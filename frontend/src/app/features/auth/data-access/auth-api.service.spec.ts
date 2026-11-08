import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../../environments/environment';
import { AuthApiService } from './auth-api.service';
import { AuthResponse, UserResponse } from './auth.models';

describe('AuthApiService', () => {
  let api: AuthApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(AuthApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
  });

  it('calls login endpoint and returns auth response', () => {
    let authResponse: AuthResponse | undefined;

    api.login({ email: 'user@skillgap.io', password: 'password' }).subscribe((res) => (authResponse = res));

    const req = http.expectOne(`${environment.apiUrl}/auth/login`);
    expect(req.request.method).toBe('POST');
    req.flush({
      token: 'jwt.token',
      tokenType: 'Bearer',
      expiresInSeconds: 3600,
      user: {
        id: 1,
        email: 'user@skillgap.io',
        fullName: 'User One',
        role: 'LEARNER',
        targetJobId: null,
      },
    });

    expect(authResponse?.token).toBe('jwt.token');
    expect(authResponse?.user.id).toBe(1);
  });

  it('calls getCurrentUser and returns authenticated profile', () => {
    let userResponse: UserResponse | undefined;

    api.getCurrentUser().subscribe((res) => (userResponse = res));

    const req = http.expectOne(`${environment.apiUrl}/users/me`);
    expect(req.request.method).toBe('GET');
    req.flush({
      id: 1,
      email: 'user@skillgap.io',
      fullName: 'User One',
      role: 'LEARNER',
      targetJobId: 5,
    });

    expect(userResponse?.targetJobId).toBe(5);
  });

  it('calls setTargetJob using PUT /users/me/target-job', () => {
    let updatedProfile: UserResponse | undefined;

    api.setTargetJob({ jobId: 2 }).subscribe((res) => (updatedProfile = res));

    const req = http.expectOne(`${environment.apiUrl}/users/me/target-job`);
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual({ jobId: 2 });

    req.flush({
      id: 1,
      email: 'user@skillgap.io',
      fullName: 'User One',
      role: 'LEARNER',
      targetJobId: 2,
    });

    expect(updatedProfile?.targetJobId).toBe(2);
  });
});

