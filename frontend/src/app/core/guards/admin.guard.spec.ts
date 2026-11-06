import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree } from '@angular/router';
import { adminGuard } from './admin.guard';
import { AuthSessionService } from '../../features/auth/data-access/auth-session.service';
import { UserRole } from '../../features/auth/data-access/auth.models';

describe('adminGuard', () => {
  let authSession: jasmine.SpyObj<AuthSessionService>;
  let router: jasmine.SpyObj<Router>;

  const mockRoute = {} as ActivatedRouteSnapshot;
  const mockState = {} as RouterStateSnapshot;

  beforeEach(() => {
    authSession = jasmine.createSpyObj('AuthSessionService', ['role']);
    router = jasmine.createSpyObj('Router', ['createUrlTree']);
    router.createUrlTree.and.returnValue('/' as unknown as UrlTree);

    TestBed.configureTestingModule({
      providers: [
        { provide: AuthSessionService, useValue: authSession },
        { provide: Router, useValue: router },
      ],
    });
  });

  it('should block access and redirect to root when user has no role', () => {
    authSession.role.and.returnValue(null);

    const result = TestBed.runInInjectionContext(() => adminGuard(mockRoute, mockState));

    expect(result).not.toBeTrue();
    expect(router.createUrlTree).toHaveBeenCalledWith(['/']);
  });

  it('should block access and redirect to root when user is LEARNER', () => {
    authSession.role.and.returnValue(UserRole.LEARNER);

    const result = TestBed.runInInjectionContext(() => adminGuard(mockRoute, mockState));

    expect(result).not.toBeTrue();
    expect(router.createUrlTree).toHaveBeenCalledWith(['/']);
  });

  it('should allow access when user is ADMIN', () => {
    authSession.role.and.returnValue(UserRole.ADMIN);

    const result = TestBed.runInInjectionContext(() => adminGuard(mockRoute, mockState));

    expect(result).toBeTrue();
  });
});
