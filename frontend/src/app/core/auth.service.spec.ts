import { TestBed } from '@angular/core/testing';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Router } from '@angular/router';
import { AuthService, currentAuthToken } from './auth.service';
import { authInterceptor } from './auth.interceptor';
import { HttpClient } from '@angular/common/http';

describe('AuthService', () => {
  let auth: AuthService;
  let http: HttpTestingController;
  let client: HttpClient;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        AuthService,
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        { provide: Router, useValue: { navigateByUrl: jasmine.createSpy('navigateByUrl') } }
      ]
    });
    auth = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
    client = TestBed.inject(HttpClient);
  });

  afterEach(() => {
    http.verify();
    auth.logout();
    localStorage.clear();
  });

  it('stores the login session and exposes the current token', () => {
    auth.login('admin@erp.local', 'admin123').subscribe();

    const request = http.expectOne('/api/v1/auth/login');
    request.flush({ token: 'signed-token', nom: 'Admin', email: 'admin@erp.local', roles: ['ADMINISTRATEUR'] });

    expect(auth.isLoggedIn()).toBeTrue();
    expect(currentAuthToken()).toBe('signed-token');
    expect(auth.currentUser()?.email).toBe('admin@erp.local');
  });

  it('adds bearer token to API requests', () => {
    auth.login('admin@erp.local', 'admin123').subscribe();
    http.expectOne('/api/v1/auth/login')
      .flush({ token: 'signed-token', nom: 'Admin', email: 'admin@erp.local', roles: ['ADMINISTRATEUR'] });

    client.get('/api/v1/dashboard').subscribe();

    const request = http.expectOne('/api/v1/dashboard');
    expect(request.request.headers.get('Authorization')).toBe('Bearer signed-token');
    request.flush({});
  });

  it('clears the session on logout', () => {
    auth.login('admin@erp.local', 'admin123').subscribe();
    http.expectOne('/api/v1/auth/login')
      .flush({ token: 'signed-token', nom: 'Admin', email: 'admin@erp.local', roles: ['ADMINISTRATEUR'] });

    auth.logout();

    expect(auth.isLoggedIn()).toBeFalse();
    expect(currentAuthToken()).toBeNull();
  });
});
