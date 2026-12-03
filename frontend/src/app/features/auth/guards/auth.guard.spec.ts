import { TestBed } from '@angular/core/testing';
import { provideRouter, Router, UrlTree } from '@angular/router';
import { AuthSessionService } from '../data-access/auth-session.service';
import { UserRole } from '../data-access/auth.models';
import { learnerDashboardGuard } from './auth.guard';

describe('learnerDashboardGuard', () => {
  let role: UserRole;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: AuthSessionService, useValue: { role: () => role } },
      ],
    });
  });

  it('redirects an admin to the framework administration page', () => {
    role = 'ADMIN';
    const result = TestBed.runInInjectionContext(() => learnerDashboardGuard(
      TestBed.inject(Router).routerState.snapshot.root,
      TestBed.inject(Router).routerState.snapshot,
    ));

    expect(result instanceof UrlTree && result.toString()).toBe('/admin/framework');
  });

  it('allows a learner to open the dashboard', () => {
    role = 'LEARNER';
    const state = TestBed.inject(Router).routerState.snapshot;

    expect(TestBed.runInInjectionContext(() => learnerDashboardGuard(state.root, state))).toBeTrue();
  });
});
