import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AppRole, AuthService } from './auth.service';

/** Garde de route : l'écran n'est accessible qu'avec le rôle indiqué. */
export function roleGuard(role: AppRole): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    if (auth.hasRole(role)) {
      return true;
    }
    return inject(Router).createUrlTree(['/forbidden']);
  };
}

/** Redirige vers l'espace correspondant au rôle de l'utilisateur. */
export const homeRedirect: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.hasRole('ADVISOR')) {
    return router.createUrlTree(['/advisor/dashboard']);
  }
  if (auth.hasRole('CLIENT')) {
    return router.createUrlTree(['/client/credit-request']);
  }
  return router.createUrlTree(['/forbidden']);
};
