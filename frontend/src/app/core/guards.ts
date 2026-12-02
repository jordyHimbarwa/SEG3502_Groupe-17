import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { UserRole } from './models';
import { AuthService } from './auth.service';

/** Exige une session ; sinon redirige vers la page de connexion. */
export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  return auth.isLoggedIn() ? true : inject(Router).createUrlTree(['/connexion'], { queryParams: { retour: state.url } });
};

/** Exige un rôle ; l'autorisation réelle est vérifiée par le back-end. */
export function roleGuard(role: UserRole): CanActivateFn {
  return (_route, state) => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (!auth.isLoggedIn()) return router.createUrlTree(['/connexion'], { queryParams: { retour: state.url } });
    return auth.hasRole(role) ? true : router.createUrlTree(['/']);
  };
}

/** Une réponse 401 (session expirée) ramène l'utilisateur au statut de visiteur. */
export const sessionExpiryInterceptor: HttpInterceptorFn = (request, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return next(request).pipe(
    catchError((error: HttpErrorResponse) => {
      if (error.status === 401 && !request.url.startsWith('/api/auth/') && auth.isLoggedIn()) {
        auth.expire();
        router.navigate(['/connexion'], { queryParams: { retour: router.url, expiree: 1 } });
      }
      return throwError(() => error);
    }),
  );
};
