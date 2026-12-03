import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthSessionService } from '../data-access/auth-session.service';

export const authGuard: CanActivateFn = (_, state) => {
  const session = inject(AuthSessionService);
  const router = inject(Router);
  return session.token()
    ? true
    : router.createUrlTree(['/login'], { queryParams: { redirect: state.url } });
};

export const learnerDashboardGuard: CanActivateFn = () => {
  const session = inject(AuthSessionService);
  return session.role() === 'ADMIN' ? inject(Router).createUrlTree(['/admin/framework']) : true;
};

export const guestGuard: CanActivateFn = () => {
  const session = inject(AuthSessionService);
  const router = inject(Router);
  return session.token() ? router.createUrlTree(['/dashboard']) : true;
};
