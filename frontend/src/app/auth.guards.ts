import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Role } from './models';
import { AuthService } from './services/auth.service';

/** Only logged-in users may open the page. */
export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.isLoggedIn() ? true : inject(Router).createUrlTree(['/login']);
};

/** Only users with one of the given roles may open the page. The backend checks again. */
export function roleGuard(...roles: Role[]): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    if (!auth.isLoggedIn()) {
      return inject(Router).createUrlTree(['/login']);
    }
    return auth.hasRole(...roles) ? true : inject(Router).createUrlTree(['/tickets']);
  };
}
