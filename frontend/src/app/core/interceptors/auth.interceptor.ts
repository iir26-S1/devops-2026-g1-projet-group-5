import { HttpInterceptorFn } from '@angular/common/http';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const token = localStorage.getItem('auth_token') || sessionStorage.getItem('auth_token');

  if (token) {
    const authHeaderValue =
      token.startsWith('Basic ') || token.startsWith('Bearer ')
        ? token
        : `Bearer ${token}`;

    const cloned = req.clone({
      setHeaders: {
        Authorization: authHeaderValue,
      },
    });
    return next(cloned);
  }

  return next(req);
};

