import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, map, of } from 'rxjs';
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

export const entryGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (!auth.isLoggedIn()) return router.parseUrl('/login');
  if (!auth.sessionNeedsRefresh()) return router.parseUrl(auth.homeUrl());
  return auth.refreshSession().pipe(
    map(() => router.parseUrl(auth.homeUrl())),
    catchError(() => {
      auth.logout();
      return of(router.parseUrl('/login'));
    })
  );
};

export const permissionGuard: CanActivateFn = route => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const permission = route.data?.['permission'] as string | undefined;
  if (!permission || auth.hasPermission(permission)) return true;
  if (!auth.sessionNeedsRefresh()) return router.parseUrl(auth.homeUrl());
  return auth.refreshSession().pipe(
    map(() => auth.hasPermission(permission) ? true : router.parseUrl(auth.homeUrl())),
    catchError(() => {
      auth.logout();
      return of(router.parseUrl('/login'));
    })
  );
};
