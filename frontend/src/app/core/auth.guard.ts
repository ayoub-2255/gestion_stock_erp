import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.isLoggedIn()) {
    if (auth.currentUser()?.mustChangePassword && state.url !== '/profil') {
      return router.parseUrl('/profil');
    }
    return true;
  }
  return router.parseUrl('/login');
};
