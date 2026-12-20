
import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { LoadingService } from '../services/loading';
import { AuthService } from '../services/auth.service';
import { finalize, from, switchMap } from 'rxjs';

export const loadingInterceptorInterceptor: HttpInterceptorFn = (req, next) => {
  const loadingService = inject(LoadingService);
  const authService = inject(AuthService);

  loadingService.setLoading(true);

  return from(authService.getValidToken()).pipe(
    switchMap(token => {
      const authReq = token
        ? req.clone({
          setHeaders: {
            Authorization: `Bearer ${token}`
          }
        })
        : req;

      return next(authReq);
    }),
    finalize(() => loadingService.setLoading(false))
  );
};
