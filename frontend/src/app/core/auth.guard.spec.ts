import { TestBed } from '@angular/core/testing';
import { Router, UrlTree } from '@angular/router';
import { firstValueFrom, of } from 'rxjs';
import { entryGuard, permissionGuard } from './auth.guard';
import { AuthService } from './auth.service';

describe('entryGuard', () => {
  const router = jasmine.createSpyObj<Router>('Router', ['parseUrl']);
  const auth = jasmine.createSpyObj<AuthService>('AuthService', [
    'isLoggedIn',
    'sessionNeedsRefresh',
    'homeUrl'
  ]);

  beforeEach(() => {
    router.parseUrl.and.callFake(path => ({ path }) as unknown as UrlTree);
    TestBed.configureTestingModule({ providers: [
      { provide: Router, useValue: router },
      { provide: AuthService, useValue: auth }
    ]});
  });

  it('redirects an authenticated user to the dashboard', () => {
    auth.isLoggedIn.and.returnValue(true);
    auth.sessionNeedsRefresh.and.returnValue(false);
    auth.homeUrl.and.returnValue('/dashboard');
    const result = TestBed.runInInjectionContext(() => entryGuard({} as any, {} as any));
    expect(router.parseUrl).toHaveBeenCalledWith('/dashboard');
    expect(result).toEqual(jasmine.objectContaining({ path: '/dashboard' }) as any);
  });

  it('redirects a guest to the login page', () => {
    auth.isLoggedIn.and.returnValue(false);
    const result = TestBed.runInInjectionContext(() => entryGuard({} as any, {} as any));
    expect(router.parseUrl).toHaveBeenCalledWith('/login');
    expect(result).toEqual(jasmine.objectContaining({ path: '/login' }) as any);
  });
});

describe('permissionGuard', () => {
  const router = jasmine.createSpyObj<Router>('Router', ['parseUrl']);
  const auth = jasmine.createSpyObj<AuthService>('AuthService', [
    'hasPermission',
    'currentUser',
    'refreshSession',
    'sessionNeedsRefresh',
    'homeUrl',
    'logout'
  ]);

  beforeEach(() => {
    router.parseUrl.and.callFake(path => ({ path }) as unknown as UrlTree);
    TestBed.configureTestingModule({ providers: [
      { provide: Router, useValue: router },
      { provide: AuthService, useValue: auth }
    ]});
  });

  it('refreshes a legacy session before deciding access', async () => {
    auth.currentUser.and.returnValue({
      nom: 'Admin',
      email: 'admin@erp.local',
      roles: ['ADMINISTRATEUR']
    } as any);
    auth.hasPermission.and.returnValues(false, true);
    auth.sessionNeedsRefresh.and.returnValue(true);
    auth.refreshSession.and.returnValue(of({} as any));

    const decision = TestBed.runInInjectionContext(() => permissionGuard(
      { data: { permission: 'DASHBOARD_VIEW' } } as any,
      { url: '/dashboard' } as any
    ));

    expect(await firstValueFrom(decision as any)).toBeTrue();
    expect(auth.refreshSession).toHaveBeenCalled();
  });

  it('never redirects a denied dashboard back to itself', () => {
    auth.currentUser.and.returnValue({
      nom: 'Sans accès',
      email: 'limited@erp.local',
      roles: ['CUSTOM'],
      role: 'CUSTOM',
      permissions: []
    });
    auth.hasPermission.and.returnValue(false);
    auth.sessionNeedsRefresh.and.returnValue(false);
    auth.homeUrl.and.returnValue('/profil');

    TestBed.runInInjectionContext(() => permissionGuard(
      { data: { permission: 'DASHBOARD_VIEW' } } as any,
      { url: '/dashboard' } as any
    ));

    expect(router.parseUrl).not.toHaveBeenCalledWith('/dashboard');
  });
});
