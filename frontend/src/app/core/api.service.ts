import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';

export interface ApiHealth {
  status: string;
  service?: string;
  timestamp?: string;
}
export interface PageResponse<T> { content: T[]; page: number; size: number; totalElements: number; totalPages: number; }
export type ReportType = 'stock' | 'sales' | 'purchases' | 'payments' | 'audit';
export interface ReportFilters { dateFrom?:string;dateTo?:string;partner?:string;categoryId?:number;status?:string;paymentType?:string;lowStock?:boolean;title?:string;search?:string;action?:string;from?:string;to?:string; }

export interface Category {
  id: number;
  nom: string;
  description?: string | null;
  createdAt?: string;
}

export interface Product {
  id: number;
  reference: string;
  designation: string;
  description?: string | null;
  categoryId?: number | null;
  categorie?: string | null;
  marque?: string | null;
  unite?: string | null;
  stockActuel: number;
  stockMinimum: number;
  stockMaximum?: number;
  prixAchat: number;
  prixVente: number;
  fournisseurPrincipal?: string | null;
}

export interface ProductFilters {
  search?: string;
  categoryId?: number | null;
  lowStock?: boolean;
}

export interface Referentials {
  categories: Category[];
  sousCategories: Array<{ id: number; nom: string; categoryId: number }>;
  marques: Array<{ id: number; nom: string }>;
  unites: Array<{ id: number; nom: string }>;
}

export interface Warehouse {
  id: number;
  nom: string;
  adresse?: string | null;
  capacite: number;
  usedCapacity?: number; remainingCapacity?: number; productCount?: number;
}

export interface StockMovement {
  id: number;
  type: string;
  produit?: string | null;
  quantite: number;
  date: string;
  utilisateur?: string | null;
  productId?: number | null;
  warehouseId?: number | null; warehouseName?: string | null;
}

export interface StockAlert {
  id: number;
  reference: string;
  designation: string;
  stockActuel: number;
  stockMinimum: number;
  categorie?: string | null;
}

export interface Order {
  id: number;
  numero: string;
  client?: string;
  fournisseur?: string;
  statut: string;
  total: number;
  date: string;
  stockApplied?: boolean;
  lignes?: OrderLine[];
  warehouseId?: number | null;
}

export interface OrderLine {
  id?: number;
  productId?: number | null;
  reference?: string;
  designation?: string | null;
  quantite: number;
  prixUnitaire: number;
  remise: number;
  tva: number;
  totalLigne?: number;
}

export interface Payment {
  id: number;
  reference: string;
  type: string;
  montant: number;
  statut: string;
  partnerType?: string | null;
  partnerName?: string | null;
  orderType?: string | null;
  orderId?: number | null;
  date?: string | null;
}

export interface Shipment {
  id: number;
  reference: string;
  mode: string;
  port?: string | null;
  statut: string;
  eta?: string | null;
}

export interface Client {
  id: number;
  nomSociete: string;
  ice?: string | null;
  adresse?: string | null;
  telephone?: string | null;
  email?: string | null;
  pays?: string | null;
  ville?: string | null;
  plafondCredit: number;
  logoPath?: string | null;
  totalVentes?: number;
  dernieresCommandes?: Order[];
}

export interface Supplier {
  id: number;
  raisonSociale: string;
  ice?: string | null;
  if?: string | null;
  rc?: string | null;
  adresse?: string | null;
  telephone?: string | null;
  email?: string | null;
  pays?: string | null;
  ville?: string | null;
  logoPath?: string | null;
}

export interface UserAccount {
  id: number;
  nom: string;
  email: string;
  role: string;
  actif: boolean;
  lastLoginAt?: string | null;
  createdAt?: string;
  mustChangePassword?: boolean;
  photoPath?: string | null;
}

export interface Role { code:string;nom:string;protectedRole:boolean;userCount:number;permissions:string[]; }
export interface PermissionDefinition { code:string;module:string;label:string;level:'VIEW'|'MANAGE'|'EXPORT'; }

export interface Profile { id: number; nom: string; email: string; role: string; photoPath?: string | null; mustChangePassword: boolean; }

export interface DashboardData {
  [key: string]: unknown;
}

export interface AuditEvent {
  id: number;
  actor?: string;
  action: string;
  entityName?: string;
  entityId?: string;
  createdAt: string;
}

export interface CategoryRequest {
  nom: string | null;
  description?: string | null;
}

export interface ProductRequest {
  reference: string | null;
  designation: string | null;
  description?: string | null;
  categoryId?: number | null;
  categorie?: string | null;
  marque?: string | null;
  unite?: string | null;
  stockActuel?: number | null;
  stockMinimum?: number | null;
  stockMaximum?: number | null;
  prixAchat?: number | null;
  prixVente?: number | null;
  fournisseurPrincipal?: string | null;
}

export interface WarehouseRequest {
  nom: string | null;
  adresse?: string | null;
  capacite?: number | null;
}

export interface StockMovementRequest {
  type: string | null;
  productId?: number | null;
  produit?: string | null;
  quantite?: number | null;
  utilisateur?: string | null;
  warehouseId?: number | null;
}

export interface OrderRequest {
  numero?: string | null;
  client?: string | null;
  fournisseur?: string | null;
  statut?: string | null;
  total?: number | null;
  date?: string | null;
  lignes?: OrderLineRequest[];
  warehouseId?: number | null;
}

export interface OrderLineRequest {
  productId?: number | null;
  designation?: string | null;
  quantite?: number | null;
  prixUnitaire?: number | null;
  remise?: number | null;
  tva?: number | null;
}

export interface PaymentRequest {
  reference?: string | null;
  type?: string | null;
  montant?: number | null;
  statut?: string | null;
  partnerType?: string | null;
  partnerName?: string | null;
  orderType?: string | null;
  orderId?: number | null;
  date?: string | null;
}

export interface ShipmentRequest {
  reference?: string | null;
  mode?: string | null;
  port?: string | null;
  statut?: string | null;
  eta?: string | null;
}

export interface ClientRequest {
  nomSociete: string | null;
  ice?: string | null;
  adresse?: string | null;
  telephone?: string | null;
  email?: string | null;
  pays?: string | null;
  ville?: string | null;
  plafondCredit?: number | null;
}

export interface SupplierRequest {
  raisonSociale: string | null;
  ice?: string | null;
  identifiantFiscal?: string | null;
  rc?: string | null;
  adresse?: string | null;
  telephone?: string | null;
  email?: string | null;
  pays?: string | null;
  ville?: string | null;
}

@Injectable({ providedIn: 'root' })
export class ApiService {
  constructor(private http: HttpClient) {}

  health() { return this.http.get<ApiHealth>('/api/v1/system/health'); }
  pagedList<T>(resource: 'categories'|'products'|'clients'|'suppliers'|'sales'|'purchases'|'payments'|'users'|'movements'|'warehouses'|'shipments'|'alerts', filters: Record<string, string|number|boolean|null|undefined>={}) { let params=new HttpParams();Object.entries(filters).forEach(([k,v])=>{if(v!==undefined&&v!==''&&v!==null)params=params.set(k,String(v));});return this.http.get<PageResponse<T>>(`/api/v1/pages/${resource}`,{params}); }
  dashboard() { return this.http.get<DashboardData>('/api/v1/dashboard'); }

  categories() { return this.http.get<Category[]>('/api/v1/catalog/categories'); }
  addCategory(category: CategoryRequest) { return this.http.post<Category>('/api/v1/catalog/categories', category); }
  updateCategory(id: number, category: CategoryRequest) { return this.http.put<Category>(`/api/v1/catalog/categories/${id}`, category); }
  deleteCategory(id: number) { return this.http.delete<void>(`/api/v1/catalog/categories/${id}`); }
  referentials() { return this.http.get<Referentials>('/api/v1/catalog/referentials'); }

  products(filters: ProductFilters = {}) {
    let params = new HttpParams();
    if (filters.search) params = params.set('search', filters.search);
    if (filters.categoryId) params = params.set('categoryId', filters.categoryId);
    if (filters.lowStock) params = params.set('lowStock', true);
    return this.http.get<Product[]>('/api/v1/catalog/products', { params });
  }
  addProduct(product: ProductRequest) { return this.http.post<Product>('/api/v1/catalog/products', product); }
  updateProduct(id: number, product: ProductRequest) { return this.http.put<Product>(`/api/v1/catalog/products/${id}`, product); }
  deleteProduct(id: number) { return this.http.delete<void>(`/api/v1/catalog/products/${id}`); }

  warehouses() { return this.http.get<Warehouse[]>('/api/v1/inventory/warehouses'); }
  addWarehouse(warehouse: WarehouseRequest) { return this.http.post<Warehouse>('/api/v1/inventory/warehouses', warehouse); }
  updateWarehouse(id: number, warehouse: WarehouseRequest) { return this.http.put<Warehouse>(`/api/v1/inventory/warehouses/${id}`, warehouse); }
  movements() { return this.http.get<StockMovement[]>('/api/v1/inventory/movements'); }
  addMovement(movement: StockMovementRequest) { return this.http.post<StockMovement>('/api/v1/inventory/movements', movement); }
  alerts() { return this.http.get<StockAlert[]>('/api/v1/inventory/alerts'); }

  sales() { return this.http.get<Order[]>('/api/v1/sales'); }
  addSale(sale: OrderRequest) { return this.http.post<Order>('/api/v1/sales', sale); }
  updateSale(id: number, sale: OrderRequest) { return this.http.put<Order>(`/api/v1/sales/${id}`, sale); }
  updateSaleStatus(id: number, statut: string) { return this.http.patch<Order>(`/api/v1/sales/${id}/status`, { statut }); }
  updateSalesStatus(ids:number[],statut:string){return this.http.patch<Order[]>('/api/v1/sales/status',{ids,statut});}
  purchases() { return this.http.get<Order[]>('/api/v1/purchases'); }
  addPurchase(purchase: OrderRequest) { return this.http.post<Order>('/api/v1/purchases', purchase); }
  updatePurchase(id: number, purchase: OrderRequest) { return this.http.put<Order>(`/api/v1/purchases/${id}`, purchase); }
  updatePurchaseStatus(id: number, statut: string) { return this.http.patch<Order>(`/api/v1/purchases/${id}/status`, { statut }); }
  updatePurchasesStatus(ids:number[],statut:string){return this.http.patch<Order[]>('/api/v1/purchases/status',{ids,statut});}
  payments() { return this.http.get<Payment[]>('/api/v1/finance/payments'); }
  addPayment(payment: PaymentRequest) { return this.http.post<Payment>('/api/v1/finance/payments', payment); }
  updatePayment(id: number, payment: PaymentRequest) { return this.http.put<Payment>(`/api/v1/finance/payments/${id}`, payment); }
  updatePaymentStatus(id: number, statut: string) { return this.http.patch<Payment>(`/api/v1/finance/payments/${id}/status`, { statut }); }
  shipments() { return this.http.get<Shipment[]>('/api/v1/import-export/shipments'); }
  addShipment(shipment: ShipmentRequest) { return this.http.post<Shipment>('/api/v1/import-export/shipments', shipment); }
  updateShipment(id: number, shipment: ShipmentRequest) { return this.http.put<Shipment>(`/api/v1/import-export/shipments/${id}`, shipment); }
  updateShipmentStatus(id: number, statut: string) { return this.http.patch<Shipment>(`/api/v1/import-export/shipments/${id}/status`, { statut }); }

  clients() { return this.http.get<Client[]>('/api/v1/partners/clients'); }
  clientDetails(id: number) { return this.http.get<Client>(`/api/v1/partners/clients/${id}`); }
  addClient(client: ClientRequest) { return this.http.post<Client>('/api/v1/partners/clients', client); }
  updateClient(id: number, client: ClientRequest) { return this.http.put<Client>(`/api/v1/partners/clients/${id}`, client); }
  suppliers() { return this.http.get<Supplier[]>('/api/v1/partners/suppliers'); }
  warehouseDetails(id:number){return this.http.get<Warehouse & {stocks:Array<{productId:number;reference:string;designation:string;quantity:number}>}>(`/api/v1/inventory/warehouses/${id}`);}
  supplierDetails(id: number) { return this.http.get<Supplier & { totalAchats: number; dernieresCommandes: Order[] }>(`/api/v1/partners/suppliers/${id}`); }
  addSupplier(supplier: SupplierRequest) { return this.http.post<Supplier>('/api/v1/partners/suppliers', supplier); }
  updateSupplier(id: number, supplier: SupplierRequest) { return this.http.put<Supplier>(`/api/v1/partners/suppliers/${id}`, supplier); }

  ai(question: string) { return this.http.post<{ answer: string; provider?: string }>('/api/v1/ai/chat', { question }); }
  auditEvents(filters: {page?:number;size?:number;search?:string;action?:string;actor?:string;from?:string;to?:string}={}) { let params=new HttpParams();Object.entries(filters).forEach(([k,v])=>{if(v!==undefined&&v!=='')params=params.set(k,String(v));});return this.http.get<PageResponse<AuditEvent>>('/api/v1/audit/events',{params}); }
  auditActions(){return this.http.get<string[]>('/api/v1/audit/actions');}
  adminUsers() { return this.http.get<UserAccount[]>('/api/v1/admin/users'); }
  updateUser(id: number, payload: { role: UserAccount['role']; actif: boolean }) { return this.http.patch<UserAccount>(`/api/v1/admin/users/${id}`, payload); }
  updateUsers(updates: Array<{ id: number; role: UserAccount['role']; actif: boolean }>) { return this.http.patch<UserAccount[]>('/api/v1/admin/users/bulk', updates); }
  createUser(payload: { nom: string; email: string; password: string; role: UserAccount['role']; actif: boolean }) { return this.http.post<UserAccount>('/api/v1/admin/users', payload); }
  resetUserPassword(id: number) { return this.http.post<{ temporaryPassword: string; message: string }>(`/api/v1/admin/users/${id}/reset-password`, {}); }
  roles(){return this.http.get<Role[]>('/api/v1/admin/roles');}
  permissionDefinitions(){return this.http.get<PermissionDefinition[]>('/api/v1/admin/roles/permissions');}
  createRole(payload:{nom:string;permissions:string[]}){return this.http.post<Role>('/api/v1/admin/roles',payload);}
  updateRole(code:string,payload:{nom:string;permissions:string[]}){return this.http.put<Role>(`/api/v1/admin/roles/${code}`,payload);}
  deleteRole(code:string){return this.http.delete<void>(`/api/v1/admin/roles/${code}`);}
  activeUsers() { return this.http.get<UserAccount[]>('/api/v1/users/active'); }

  profile() { return this.http.get<Profile>('/api/v1/profile'); }
  updateProfile(nom: string) { return this.http.put<Profile>('/api/v1/profile', { nom }); }
  changePassword(currentPassword: string, newPassword: string) { return this.http.post<{ message: string }>('/api/v1/profile/password', { currentPassword, newPassword }); }
  uploadMedia(entity: 'profile' | 'client' | 'supplier', id: number, file: File) { const body = new FormData(); body.append('file', file); return this.http.post<{ path: string; url: string }>(`/api/v1/media/${entity}/${id}`, body); }

  downloadReport(type: ReportType, format: 'csv' | 'xlsx' | 'pdf', filters: ReportFilters = {}) {
    let params=new HttpParams();Object.entries(filters).forEach(([key,value])=>{if(value!==undefined&&value!==''&&value!==false)params=params.set(key,String(value));});
    return this.http.get(`/api/v1/reports/${type}.${format}`, { responseType: 'blob', observe: 'response', params });
  }
  downloadDocument(kind: 'sale' | 'purchase' | 'client' | 'supplier', id: number) { return this.http.get(`/api/v1/reports/documents/${kind}/${id}.pdf`, { responseType: 'blob' }); }
}
