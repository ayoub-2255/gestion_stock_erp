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
import { authGuard, entryGuard,permissionGuard } from './core/auth.guard';
import { ClientsComponent } from './features/clients.component';
import { LandingComponent } from './features/landing.component';
import { ProfileComponent } from './features/profile.component';

export const routes: Routes = [
  { path: 'login', component: LoginComponent },
  { path: 'register', component: RegisterComponent },
  { path: 'forgot-password', component: ForgotPasswordComponent },
  { path: '', component: LandingComponent, canActivate: [entryGuard] },
  { path: 'dashboard', component: DashboardComponent, canActivate: [authGuard,permissionGuard],data:{permission:'DASHBOARD_VIEW'} },
  { path: 'produits', component: ProductsComponent, canActivate: [authGuard,permissionGuard],data:{permission:'PRODUCTS_VIEW'} },
  { path: 'categories', component: CategoriesComponent, canActivate: [authGuard,permissionGuard],data:{permission:'CATEGORIES_VIEW'} },
  { path: 'fournisseurs', component: SuppliersComponent, canActivate: [authGuard,permissionGuard],data:{permission:'SUPPLIERS_VIEW'} },
  { path: 'clients', component: ClientsComponent, canActivate: [authGuard,permissionGuard],data:{permission:'CLIENTS_VIEW'} },
  { path: 'profil', component: ProfileComponent, canActivate: [authGuard] },
  { path: 'stock', component: StockComponent, canActivate: [authGuard,permissionGuard],data:{permission:'STOCK_VIEW'} },
  { path: 'mouvements', component: MovementsComponent, canActivate: [authGuard,permissionGuard],data:{permission:'MOVEMENTS_VIEW'} },
  { path: 'depots', component: WarehousesComponent, canActivate: [authGuard,permissionGuard],data:{permission:'WAREHOUSES_VIEW'} },
  { path: 'ventes', component: SalesComponent, canActivate: [authGuard,permissionGuard],data:{permission:'SALES_VIEW'} },
  { path: 'achats', component: PurchasesComponent, canActivate: [authGuard,permissionGuard],data:{permission:'PURCHASES_VIEW'} },
  { path: 'finance', component: FinanceComponent, canActivate: [authGuard,permissionGuard],data:{permission:'FINANCE_VIEW'} },
  { path: 'import-export', component: ShipmentsComponent, canActivate: [authGuard,permissionGuard],data:{permission:'SHIPMENTS_VIEW'} },
  { path: 'operations', redirectTo: 'ventes', pathMatch: 'full' },
  { path: 'ia', component: AiComponent, canActivate: [authGuard,permissionGuard],data:{permission:'AI_USE'} },
  { path: 'audit', component: AuditComponent, canActivate: [authGuard,permissionGuard],data:{permission:'AUDIT_VIEW'} },
  { path: 'utilisateurs', component: UsersComponent, canActivate: [authGuard,permissionGuard],data:{permission:'USERS_VIEW'} },
  { path: '**', redirectTo: '' }
];
