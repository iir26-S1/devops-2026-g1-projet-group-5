import { inject } from '@angular/core';
import { CanActivateFn, Router, UrlTree } from '@angular/router';
import { AuthSessionService } from '../../features/auth/data-access/auth-session.service';

export const adminGuard: CanActivateFn = (): boolean | UrlTree => {
  const authSession = inject(AuthSessionService);
  const router = inject(Router);

  if (authSession.role() === 'ADMIN') {
    return true;
  }

  return router.createUrlTree(['/']);
};
