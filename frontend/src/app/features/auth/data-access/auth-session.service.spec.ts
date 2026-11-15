import { TestBed, fakeAsync, tick } from '@angular/core/testing';
import { AuthResponse } from './auth.models';
import { AuthSessionService } from './auth-session.service';

function response(expiresInSeconds: number): AuthResponse {
  return {
    token: 'signed-token',
    tokenType: 'Bearer',
    expiresInSeconds,
    user: {
      id: 42,
      email: 'candidate@engineering.org',
      fullName: 'Candidate User',
      role: 'LEARNER',
      targetJobId: null
    }
  };
}

describe('AuthSessionService', () => {
  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({});
  });

  afterEach(() => {
    sessionStorage.clear();
  });

  it('stores and clears the active bearer session', () => {
    const service = TestBed.inject(AuthSessionService);

    service.start(response(3600));

    expect(service.authenticated()).toBeTrue();
    expect(service.token()).toBe('signed-token');
    expect(service.user()?.email).toBe('candidate@engineering.org');

    service.end();
    expect(service.authenticated()).toBeFalse();
    expect(service.token()).toBeNull();
  });

  it('ends the session automatically when the token expires', fakeAsync(() => {
    const service = TestBed.inject(AuthSessionService);

    service.start(response(1));
    tick(1001);

    expect(service.authenticated()).toBeFalse();
    expect(service.token()).toBeNull();
  }));

  it('updates profile and preserves token and expiration', () => {
    const service = TestBed.inject(AuthSessionService);

    service.start(response(3600));
    expect(service.user()?.targetJobId).toBeNull();

    service.updateUser({
      id: 42,
      email: 'candidate@engineering.org',
      fullName: 'Candidate User',
      role: 'LEARNER',
      targetJobId: 10,
    });

    expect(service.user()?.targetJobId).toBe(10);
    expect(service.token()).toBe('signed-token');
    expect(service.authenticated()).toBeTrue();
  });
});
