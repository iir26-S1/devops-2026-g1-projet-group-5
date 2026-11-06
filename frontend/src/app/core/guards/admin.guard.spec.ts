import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree } from '@angular/router';
import { signal } from '@angular/core';
import { adminGuard } from './admin.guard';
import { AuthSessionService } from '../../features/auth/data-access/auth-session.service';
import type { UserRole } from '../../features/auth/data-access/auth.models';

describe('adminGuard', () => {
  let roleSignal: ReturnType<typeof signal<UserRole | null>>;
  let router: jasmine.SpyObj<Router>;

  const mockRoute = {} as ActivatedRouteSnapshot;
  const mockState = {} as RouterStateSnapshot;

  beforeEach(() => {
    roleSignal = signal<UserRole | null>(null);
    router = jasmine.createSpyObj('Router', ['createUrlTree']);
    router.createUrlTree.and.returnValue('/' as unknown as UrlTree);

    TestBed.configureTestingModule({
      providers: [
        { provide: AuthSessionService, useValue: { role: roleSignal } },
        { provide: Router, useValue: router },
      ],
    });
  });

  it('should block access and redirect to root when user has no role', () => {
    roleSignal.set(null);

    const result = TestBed.runInInjectionContext(() => adminGuard(mockRoute, mockState));

    expect(result).not.toBeTrue();
    expect(router.createUrlTree).toHaveBeenCalledWith(['/']);
  });

  it('should block access and redirect to root when user is LEARNER', () => {
    roleSignal.set('LEARNER');

    const result = TestBed.runInInjectionContext(() => adminGuard(mockRoute, mockState));

    expect(result).not.toBeTrue();
    expect(router.createUrlTree).toHaveBeenCalledWith(['/']);
  });

  it('should allow access when user is ADMIN', () => {
    roleSignal.set('ADMIN');

    const result = TestBed.runInInjectionContext(() => adminGuard(mockRoute, mockState));

    expect(result).toBeTrue();
  });
});
