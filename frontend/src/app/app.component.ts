import { Component } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { NgFor, NgIf } from '@angular/common';
import { AuthService } from './core/auth.service';
import { filter } from 'rxjs';
import { ApiService } from './core/api.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, NgFor, NgIf],
  template: `
    <ng-container *ngIf="auth.isLoggedIn(); else loginOnly">
      <div class="erp-page grid min-h-screen lg:grid-cols-[236px_1fr]">
        <aside class="border-r border-slate-200 bg-white text-slate-900">
          <div class="sticky top-0 flex min-h-screen flex-col p-3">
            <div class="mb-5 flex items-center gap-3 rounded-md border border-slate-200 bg-slate-50 p-3">
              <span class="grid h-10 w-10 place-items-center rounded-md bg-slate-950 text-sm font-black text-white">AMP</span>
              <div class="min-w-0">
                <strong class="block text-base">AMP Stock</strong>
                <small class="block text-xs font-medium text-slate-500">Gestion commerciale integree</small>
              </div>
            </div>
            <nav class="grid gap-5">
              <div *ngFor="let group of navGroups">
                <p class="mb-2 px-2 text-[11px] font-black uppercase tracking-wide text-slate-400">{{ group.label }}</p>
                <a *ngFor="let item of group.items"
                   [hidden]="!canSee(item)"
                   [routerLink]="item.path"
                   routerLinkActive="bg-slate-950 text-white border-slate-950 shadow-sm"
                   [routerLinkActiveOptions]="{ exact: item.exact }"
                   class="mb-1 flex items-center justify-between rounded-md border border-transparent px-3 py-2.5 text-sm font-semibold text-slate-600 transition hover:border-slate-200 hover:bg-slate-50 hover:text-slate-950">
                  <span>{{ item.label }}</span>
                  <span class="text-xs opacity-70">{{ item.code }}</span>
                </a>
              </div>
            </nav>
            <div class="mt-auto rounded-md border border-slate-200 bg-slate-50 p-3 text-xs text-slate-500">
              <strong class="block text-slate-950">AMP Stock</strong>
              <span>Stock, achats, ventes, finance et assistant IA.</span>
            </div>
          </div>
        </aside>
        <main class="min-w-0">
          <header class="sticky top-0 z-10 flex flex-col gap-3 border-b border-slate-200 bg-white/95 px-4 py-3 backdrop-blur lg:flex-row lg:items-center lg:justify-between lg:px-6">
            <div class="min-w-0 leading-tight">
              <span class="text-xs font-black uppercase text-slate-500">Module ERP</span>
              <h1 class="mt-1 text-xl font-black text-slate-950">{{ pageTitle }}</h1>
            </div>
            <div class="flex flex-wrap items-center gap-3">
              <div class="erp-badge" [class.border-emerald-200]="backendStatus === 'UP'" [class.bg-emerald-50]="backendStatus === 'UP'" [class.text-emerald-700]="backendStatus === 'UP'" [class.border-red-200]="backendStatus !== 'UP'" [class.bg-red-50]="backendStatus !== 'UP'" [class.text-red-700]="backendStatus !== 'UP'">
                API {{ backendStatus }}
              </div>
              <a routerLink="/profil" class="flex items-center gap-3 rounded-md border border-slate-200 bg-white px-3 py-2">
                <div class="grid h-9 w-9 place-items-center rounded-md bg-slate-900 text-sm font-black text-white">{{ initials(displayUser.nom) }}</div>
                <div class="min-w-0 leading-tight">
                  <strong class="block truncate text-sm">{{ displayUser.nom }}</strong>
                  <small class="block truncate text-xs text-slate-500">{{ displayUser.email }}</small>
                  <small class="block truncate text-xs font-bold text-slate-700">{{ displayUser.roleLabel || roleLabel(displayUser.roles) }}</small>
                </div>
              </a>
              <button class="erp-button-danger" (click)="auth.logout()">Deconnexion</button>
            </div>
          </header>
          <section class="max-w-[1440px] p-4 lg:p-6">
            <router-outlet></router-outlet>
          </section>
        </main>
      </div>
    </ng-container>
    <ng-template #loginOnly>
      <router-outlet></router-outlet>
    </ng-template>
  `
})
export class AppComponent {
  pageTitle = 'Tableau de bord';
  backendStatus = '...';
  displayUser = this.auth.currentUser() ?? {
    nom: 'Utilisateur ERP',
    email: 'admin@erp.local',
    roles: ['ADMINISTRATEUR']
    ,permissions: []
  };
  private titles: Record<string, string> = {
    '/dashboard': 'Tableau de bord',
    '/produits': 'Produits',
    '/categories': 'Categories',
    '/fournisseurs': 'Fournisseurs',
    '/clients': 'Clients',
    '/profil': 'Mon profil',
    '/stock': 'Vue stock',
    '/mouvements': 'Mouvements',
    '/depots': 'Depots',
    '/ventes': 'Ventes',
    '/achats': 'Achats',
    '/finance': 'Finance',
    '/import-export': 'Import / Export',
    '/operations': 'Ventes',
    '/ia': 'Assistant IA',
    '/audit': 'Journal d audit',
    '/utilisateurs': 'Utilisateurs'
  };
  navGroups = [
    {
      label: 'Pilotage',
      items: [
        { path: '/dashboard', label: 'Tableau de bord', code: 'KPI', exact: true, permission: 'DASHBOARD_VIEW' },
        { path: '/ia', label: 'Assistant IA', code: 'AI', exact: false, permission: 'AI_USE' },
        { path: '/audit', label: 'Audit', code: 'ADM', exact: false, permission: 'AUDIT_VIEW' },
        { path: '/utilisateurs', label: 'Utilisateurs', code: 'USR', exact: false, permission: 'USERS_VIEW' }
      ]
    },
    {
      label: 'Catalogue',
      items: [
        { path: '/produits', label: 'Produits', code: 'PRD', exact: false, permission: 'PRODUCTS_VIEW' },
        { path: '/categories', label: 'Categories', code: 'CAT', exact: false, permission: 'CATEGORIES_VIEW' },
        { path: '/fournisseurs', label: 'Fournisseurs', code: 'FRS', exact: false, permission: 'SUPPLIERS_VIEW' },
        { path: '/clients', label: 'Clients', code: 'CLT', exact: false, permission: 'CLIENTS_VIEW' }
      ]
    },
    {
      label: 'Stock',
      items: [
        { path: '/stock', label: 'Vue stock', code: 'STK', exact: false, permission: 'STOCK_VIEW' },
        { path: '/mouvements', label: 'Mouvements', code: 'MVT', exact: false, permission: 'MOVEMENTS_VIEW' },
        { path: '/depots', label: 'Depots', code: 'DPT', exact: false, permission: 'WAREHOUSES_VIEW' }
      ]
    },
    {
      label: 'Operations',
      items: [
        { path: '/ventes', label: 'Ventes', code: 'VTE', exact: false, permission: 'SALES_VIEW' },
        { path: '/achats', label: 'Achats', code: 'ACH', exact: false, permission: 'PURCHASES_VIEW' },
        { path: '/finance', label: 'Finance', code: 'FIN', exact: false, permission: 'FINANCE_VIEW' },
        { path: '/import-export', label: 'Import / Export', code: 'IMP', exact: false, permission: 'SHIPMENTS_VIEW' }
      ]
    }
  ];

  constructor(public auth: AuthService, router: Router, api: ApiService) {
    if(auth.isLoggedIn())auth.refreshSession().subscribe({error:()=>{}});
    auth.user$.subscribe(user => {
      this.displayUser = user ?? auth.currentUser() ?? this.displayUser;
    });
    router.events.pipe(filter(event => event instanceof NavigationEnd)).subscribe(event => {
      const url = (event as NavigationEnd).urlAfterRedirects.split('?')[0];
      this.pageTitle = this.titles[url] ?? 'AMP Stock';
    });
    api.health().subscribe({
      next: response => this.backendStatus = response.status || 'UP',
      error: () => this.backendStatus = 'OFF'
    });
  }

  initials(name: string): string {
    return name.split(' ').filter(Boolean).slice(0, 2).map(part => part[0]).join('').toUpperCase();
  }

  canSee(item: { permission?: string }): boolean {
    return !item.permission || (this.displayUser.permissions??[]).includes(item.permission);
  }

  roleLabel(roles: string[]): string {
    const labels: Record<string, string> = {
      ADMINISTRATEUR: 'Administrateur',
      COMMERCIAL: 'Commercial',
      RESPONSABLE_STOCK: 'Responsable stock'
    };
    return roles.map(role => labels[role] || role).join(', ');
  }
}
