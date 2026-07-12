import { Routes } from '@angular/router';
import { LoginComponent } from './features/login.component';
import { RegisterComponent } from './features/register.component';
import { ForgotPasswordComponent } from './features/forgot-password.component';
import { DashboardComponent } from './features/dashboard.component';
import { ProductsComponent } from './features/products.component';
import { CategoriesComponent } from './features/categories.component';
import { SuppliersComponent } from './features/suppliers.component';
import { StockComponent } from './features/stock.component';
import { MovementsComponent } from './features/movements.component';
import { WarehousesComponent } from './features/warehouses.component';
import { SalesComponent } from './features/sales.component';
import { PurchasesComponent } from './features/purchases.component';
import { FinanceComponent } from './features/finance.component';
import { ShipmentsComponent } from './features/shipments.component';
import { AiComponent } from './features/ai.component';
import { AuditComponent } from './features/audit.component';
import { UsersComponent } from './features/users.component';
import { authGuard, entryGuard } from './core/auth.guard';
import { ClientsComponent } from './features/clients.component';
import { LandingComponent } from './features/landing.component';
import { ProfileComponent } from './features/profile.component';

export const routes: Routes = [
  { path: 'login', component: LoginComponent },
  { path: 'register', component: RegisterComponent },
  { path: 'forgot-password', component: ForgotPasswordComponent },
  { path: '', component: LandingComponent, canActivate: [entryGuard] },
  { path: 'dashboard', component: DashboardComponent, canActivate: [authGuard] },
  { path: 'produits', component: ProductsComponent, canActivate: [authGuard] },
  { path: 'categories', component: CategoriesComponent, canActivate: [authGuard] },
  { path: 'fournisseurs', component: SuppliersComponent, canActivate: [authGuard] },
  { path: 'clients', component: ClientsComponent, canActivate: [authGuard] },
  { path: 'profil', component: ProfileComponent, canActivate: [authGuard] },
  { path: 'stock', component: StockComponent, canActivate: [authGuard] },
  { path: 'mouvements', component: MovementsComponent, canActivate: [authGuard] },
  { path: 'depots', component: WarehousesComponent, canActivate: [authGuard] },
  { path: 'ventes', component: SalesComponent, canActivate: [authGuard] },
  { path: 'achats', component: PurchasesComponent, canActivate: [authGuard] },
  { path: 'finance', component: FinanceComponent, canActivate: [authGuard] },
  { path: 'import-export', component: ShipmentsComponent, canActivate: [authGuard] },
  { path: 'operations', redirectTo: 'ventes', pathMatch: 'full' },
  { path: 'ia', component: AiComponent, canActivate: [authGuard] },
  { path: 'audit', component: AuditComponent, canActivate: [authGuard] },
  { path: 'utilisateurs', component: UsersComponent, canActivate: [authGuard] },
  { path: '**', redirectTo: '' }
];
