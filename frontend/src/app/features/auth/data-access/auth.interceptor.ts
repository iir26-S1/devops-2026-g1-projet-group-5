import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { AuthSessionService } from './auth-session.service';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const session = inject(AuthSessionService);
  const router = inject(Router);
  const token = request.url.startsWith(environment.apiUrl) ? session.token() : null;
  const authenticatedRequest = token
    ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : request;

  return next(authenticatedRequest).pipe(
    catchError((error: unknown) => {
      if (
        error instanceof HttpErrorResponse &&
        error.status === 401 &&
        session.authenticated() &&
        !request.url.endsWith('/auth/login')
      ) {
        const currentRedirect = router.url.startsWith('/') ? router.url : '/dashboard';
        const problemType = typeof error.error === 'object' && error.error !== null
          ? (error.error as { type?: string }).type
          : undefined;
        session.end();
        const invalidated = problemType === '/problems/session-invalidated';
        void router.navigate(['/login'], {
          queryParams: {
            redirect: invalidated ? '/dashboard' : currentRedirect,
            ...(invalidated ? { reason: 'session-invalidated' } : {}),
          },
        });
      }
      return throwError(() => error);
    })
  );
};
