import { CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';
import { map } from 'rxjs';
import { AuthService } from './auth';
import { UserRole } from './auth.types';

export const authGuard: CanActivateFn = () => {
  const authService = inject(AuthService);
  const router = inject(Router);

  return authService.ensureAuthenticated().pipe(
    map((isAuthenticated) => isAuthenticated ? true : router.createUrlTree(['/login']))
  );
};

export const roleGuard: CanActivateFn = (route) => {
  const authService = inject(AuthService);
  const router = inject(Router);
  const roles = (route.data['roles'] || []) as UserRole[];

  return authService.ensureAuthenticated().pipe(
    map((isAuthenticated) => {
      if (!isAuthenticated) {
        return router.createUrlTree(['/login']);
      }
      if (roles.length === 0 || authService.hasAnyRole(roles)) {
        return true;
      }
      const currentUser = authService.currentUser;
      return router.createUrlTree([
        currentUser ? authService.redirectPathForRole(currentUser.role) : '/login'
      ]);
    })
  );
};
