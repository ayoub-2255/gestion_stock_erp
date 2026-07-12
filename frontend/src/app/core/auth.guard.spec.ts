import { TestBed } from '@angular/core/testing';
import { Router, UrlTree } from '@angular/router';
import { entryGuard } from './auth.guard';
import { AuthService } from './auth.service';

describe('entryGuard', () => {
  const router = jasmine.createSpyObj<Router>('Router', ['parseUrl']);
  const auth = jasmine.createSpyObj<AuthService>('AuthService', ['isLoggedIn']);

  beforeEach(() => {
    router.parseUrl.and.callFake(path => ({ path }) as unknown as UrlTree);
    TestBed.configureTestingModule({ providers: [
      { provide: Router, useValue: router },
      { provide: AuthService, useValue: auth }
    ]});
  });

  it('redirects an authenticated user to the dashboard', () => {
    auth.isLoggedIn.and.returnValue(true);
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
