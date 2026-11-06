import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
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
});
