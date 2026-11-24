import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Router } from '@angular/router';
import { environment } from '../../../../environments/environment';
import { authInterceptor } from './auth.interceptor';
import { AuthSessionService } from './auth-session.service';

describe('authInterceptor', () => {
  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        provideRouter([])
      ]
    });
  });

  afterEach(() => {
    TestBed.inject(HttpTestingController).verify();
    sessionStorage.clear();
  });

  it('adds the bearer token to backend requests', () => {
    TestBed.inject(AuthSessionService).start({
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
    });

    TestBed.inject(HttpClient).get(`${environment.apiUrl}/users/me`).subscribe();
    const request = TestBed.inject(HttpTestingController).expectOne(
      `${environment.apiUrl}/users/me`
    );

    expect(request.request.headers.get('Authorization')).toBe('Bearer signed-token');
    request.flush({});
  });

  it('ends an invalidated session and preserves the reason for the login page', () => {
    const session = TestBed.inject(AuthSessionService);
    const router = TestBed.inject(Router);
    const navigate = spyOn(router, 'navigate').and.resolveTo(true);
    session.start({
      token: 'stale-token',
      tokenType: 'Bearer',
      expiresInSeconds: 3600,
      user: {
        id: 42,
        email: 'candidate@engineering.org',
        fullName: 'Candidate User',
        role: 'LEARNER',
        targetJobId: null
      }
    });

    TestBed.inject(HttpClient).get(`${environment.apiUrl}/users/me`).subscribe({ error: () => undefined });
    const request = TestBed.inject(HttpTestingController).expectOne(`${environment.apiUrl}/users/me`);
    request.flush(
      { type: '/problems/session-invalidated', status: 401 },
      { status: 401, statusText: 'Unauthorized' }
    );

    expect(session.authenticated()).toBeFalse();
    expect(navigate).toHaveBeenCalledWith(['/login'], {
      queryParams: { redirect: '/dashboard', reason: 'session-invalidated' }
    });
  });
});
