import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree } from '@angular/router';
import { adminGuard } from './admin.guard';
import { AuthService } from '../services/auth.service';

describe('adminGuard', () => {
  let authService: AuthService;
  let router: Router;

  const mockRoute = {} as ActivatedRouteSnapshot;
  const mockState = {} as RouterStateSnapshot;

  beforeEach(() => {
    localStorage.clear();
    sessionStorage.clear();

    TestBed.configureTestingModule({
      providers: [
        AuthService,
        {
          provide: Router,
          useValue: {
            createUrlTree: jasmine.createSpy('createUrlTree').and.returnValue('/' as unknown as UrlTree),
          },
        },
      ],
    });

    authService = TestBed.inject(AuthService);
    router = TestBed.inject(Router);
  });

  afterEach(() => {
    localStorage.clear();
    sessionStorage.clear();
  });

  it('should block access and redirect to root when user is unauthenticated', () => {
    authService.setToken(null);

    const result = TestBed.runInInjectionContext(() => adminGuard(mockRoute, mockState));

    expect(result).not.toBeTrue();
    expect(router.createUrlTree).toHaveBeenCalledWith(['/']);
  });

  it('should block access and redirect to root when token is for LEARNER', () => {
    // Basic auth learner
    authService.setToken('Basic bGVhcm5lcjpsZWFybmVyMTIz');

    const result = TestBed.runInInjectionContext(() => adminGuard(mockRoute, mockState));

    expect(result).not.toBeTrue();
    expect(router.createUrlTree).toHaveBeenCalledWith(['/']);
  });

  it('should allow access when token has ADMIN role via Basic auth', () => {
    authService.setToken('Basic YWRtaW46YWRtaW4xMjM=');

    const result = TestBed.runInInjectionContext(() => adminGuard(mockRoute, mockState));

    expect(result).toBeTrue();
  });

  it('should allow access when Bearer JWT has ADMIN role claim', () => {
    // Header: {"alg":"none","typ":"JWT"}, Payload: {"sub":"admin@skillgap.io","role":"ADMIN"}
    const header = btoa(JSON.stringify({ alg: 'none', typ: 'JWT' }));
    const payload = btoa(JSON.stringify({ sub: 'admin@skillgap.io', role: 'ADMIN' }));
    const fakeJwt = `Bearer ${header}.${payload}.signature`;

    authService.setToken(fakeJwt);

    const result = TestBed.runInInjectionContext(() => adminGuard(mockRoute, mockState));

    expect(result).toBeTrue();
  });

  it('should reject access when Bearer JWT has LEARNER role claim', () => {
    const header = btoa(JSON.stringify({ alg: 'none', typ: 'JWT' }));
    const payload = btoa(JSON.stringify({ sub: 'learner@skillgap.io', role: 'LEARNER' }));
    const fakeJwt = `Bearer ${header}.${payload}.signature`;

    authService.setToken(fakeJwt);

    const result = TestBed.runInInjectionContext(() => adminGuard(mockRoute, mockState));

    expect(result).not.toBeTrue();
    expect(router.createUrlTree).toHaveBeenCalledWith(['/']);
  });
});

