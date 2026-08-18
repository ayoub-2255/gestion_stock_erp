import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { BehaviorSubject, tap } from 'rxjs';

const tokenKey = 'erp_token';
const userKey = 'erp_user';
let memoryToken: string | null = readStorageValue(tokenKey);

export interface CurrentUser {
  nom: string;
  email: string;
  roles: string[];
  role?: string;
  roleLabel?: string;
  permissions: string[];
  mustChangePassword?: boolean;
}

const authorizedHomeRoutes: ReadonlyArray<readonly [string, string]> = [
  ['DASHBOARD_VIEW', '/dashboard'],
  ['AI_USE', '/ia'],
  ['AUDIT_VIEW', '/audit'],
  ['USERS_VIEW', '/utilisateurs'],
  ['PRODUCTS_VIEW', '/produits'],
  ['CATEGORIES_VIEW', '/categories'],
  ['SUPPLIERS_VIEW', '/fournisseurs'],
  ['CLIENTS_VIEW', '/clients'],
  ['STOCK_VIEW', '/stock'],
  ['MOVEMENTS_VIEW', '/mouvements'],
  ['WAREHOUSES_VIEW', '/depots'],
  ['SALES_VIEW', '/ventes'],
  ['PURCHASES_VIEW', '/achats'],
  ['FINANCE_VIEW', '/finance'],
  ['SHIPMENTS_VIEW', '/import-export']
];

export function currentAuthToken(): string | null {
  return readStorageValue(tokenKey) ?? memoryToken;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private memoryUser: CurrentUser | null = null;
  private readonly userSubject = new BehaviorSubject<CurrentUser | null>(this.readUser());
  user$ = this.userSubject.asObservable();

  constructor(private http: HttpClient, private router: Router) {}

  login(email: string, password: string) {
    return this.http.post<AuthSession>('/api/v1/auth/login', { email, password })
      .pipe(tap(response => {
        this.storeSession(response);
      }));
  }

  register(nom: string, email: string, password: string) {
    return this.http.post<AuthSession>('/api/v1/auth/register', { nom, email, password })
      .pipe(tap(response => this.storeSession(response)));
  }

  forgotPassword(email: string) {
    return this.http.post<{ message: string; resetToken?: string }>('/api/v1/auth/forgot-password', { email });
  }

  resetPassword(token: string, password: string) {
    return this.http.post<{ message: string }>('/api/v1/auth/reset-password', { token, password });
  }

  token(): string | null {
    return currentAuthToken();
  }

  isLoggedIn(): boolean {
    return !!this.token();
  }

  currentUser(): CurrentUser | null {
    return this.userSubject.value ?? this.fallbackUser();
  }

  hasRole(...roles: string[]): boolean {
    const currentRoles = this.currentUser()?.roles ?? [];
    return roles.some(role => currentRoles.includes(role));
  }

  hasPermission(...permissions:string[]):boolean{return permissions.some(permission=>(this.currentUser()?.permissions??[]).includes(permission));}

  sessionNeedsRefresh(): boolean {
    const user = this.currentUser();
    return this.isLoggedIn() && (!user || !Array.isArray(user.permissions) || !user.role);
  }

  homeUrl(): string {
    const user = this.currentUser();
    if (user?.mustChangePassword) return '/profil';
    const permissions = user?.permissions ?? [];
    return authorizedHomeRoutes.find(([permission]) => permissions.includes(permission))?.[1] ?? '/profil';
  }

  refreshSession(){return this.http.get<AuthSession>('/api/v1/auth/session').pipe(tap(response=>this.storeSession(response)));}

  logout(): void {
    memoryToken = null;
    this.memoryUser = null;
    this.removeStorage(tokenKey);
    this.removeStorage(userKey);
    this.userSubject.next(null);
    this.router.navigateByUrl('/login');
  }

  private readUser(): CurrentUser | null {
    const raw = this.readStorage(userKey);
    if (!raw && this.memoryUser) return this.memoryUser;
    if (!raw) return this.token() ? this.fallbackUser() : null;
    try {
      return JSON.parse(raw) as CurrentUser;
    } catch {
      return this.token() ? this.fallbackUser() : null;
    }
  }

  private storeSession(response: AuthSession) {
    const user = { nom: response.nom, email: response.email, roles: response.roles, role:response.role,roleLabel:response.roleLabel,permissions:response.permissions??[], mustChangePassword: response.mustChangePassword };
    memoryToken = response.token || memoryToken;
    this.memoryUser = user;
    if(response.token)this.writeStorage(tokenKey, response.token);
    this.writeStorage(userKey, JSON.stringify(user));
    this.userSubject.next(user);
  }

  private readStorage(key: string): string | null {
    try {
      return localStorage.getItem(key);
    } catch {
      return null;
    }
  }

  private writeStorage(key: string, value: string): void {
    try {
      localStorage.setItem(key, value);
    } catch {
      // Keep the in-memory session when browser storage is unavailable.
    }
  }

  private removeStorage(key: string): void {
    try {
      localStorage.removeItem(key);
    } catch {
      // Storage may be unavailable in restricted browser modes.
    }
  }

  private fallbackUser(): CurrentUser {
    return {
      nom: 'Utilisateur ERP',
      email: 'admin@erp.local',
      roles: ['ADMINISTRATEUR']
      ,permissions: []
    };
  }
}

interface AuthSession {token:string|null;nom:string;email:string;roles:string[];role?:string;roleLabel?:string;permissions:string[];mustChangePassword?:boolean;}

function readStorageValue(key: string): string | null {
  try {
    return localStorage.getItem(key);
  } catch {
    return null;
  }
}
