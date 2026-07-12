import { Component, OnInit } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { DecimalPipe, NgFor, NgIf } from '@angular/common';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { debounceTime } from 'rxjs';

@Component({
  standalone: true,
  imports: [DecimalPipe, NgFor, NgIf, ReactiveFormsModule],
  template: `
    <div class="erp-section-head">
      <div>
        <span class="erp-kicker">Catalogue</span>
        <h2 class="erp-title">Produits</h2>
        <p class="erp-subtitle">Consultez le catalogue, filtrez rapidement, puis ouvrez la saisie seulement au besoin.</p>
      </div>
      <div class="flex flex-wrap gap-2">
        <button class="erp-button" (click)="load()" [disabled]="loading">Actualiser</button>
        <button class="erp-button-primary" (click)="openCreate()" *ngIf="canWrite">Ajouter produit</button>
      </div>
    </div>

    <div class="mb-4 grid gap-3">
      <div class="erp-alert-success" *ngIf="success">{{ success }}</div>
      <div class="erp-alert-danger" *ngIf="error">{{ error }}</div>
    </div>

    <section class="grid gap-4">
      <div class="erp-panel fixed inset-x-4 top-8 z-50 max-h-[90vh] overflow-auto shadow-2xl md:inset-x-[12vw]" *ngIf="formOpen" role="dialog" aria-modal="true">
        <div class="mb-4 flex items-start justify-between gap-3">
          <div>
            <h3 class="text-lg font-black text-slate-950">{{ editingId ? 'Modifier le produit' : 'Nouveau produit' }}</h3>
            <p class="mt-1 text-sm text-slate-500">Les fournisseurs se gerent depuis la page Fournisseurs.</p>
          </div>
          <button class="erp-button" (click)="closeForm()">Fermer</button>
        </div>
        <div class="erp-empty mb-4" *ngIf="!suppliers.length">
          Aucun fournisseur enregistre. Creez d abord un fournisseur dans Catalogue > Fournisseurs.
        </div>
        <form class="grid gap-3 md:grid-cols-2 xl:grid-cols-3" [formGroup]="form" (ngSubmit)="saveProduct()">
          <label><span class="erp-label">Reference</span><input class="erp-input" formControlName="reference"></label>
          <label><span class="erp-label">Designation</span><input class="erp-input" formControlName="designation"></label>
          <label><span class="erp-label">Categorie</span>
            <select class="erp-select" formControlName="categoryId">
              <option [ngValue]="null">Choisir</option>
              <option *ngFor="let c of categories" [ngValue]="c.id">{{ c.nom }}</option>
            </select>
          </label>
          <label><span class="erp-label">Marque</span>
            <select class="erp-select" formControlName="marque">
              <option *ngFor="let b of brands" [value]="b.nom">{{ b.nom }}</option>
            </select>
          </label>
          <label><span class="erp-label">Unite</span>
            <select class="erp-select" formControlName="unite">
              <option *ngFor="let u of units" [value]="u.nom">{{ u.nom }}</option>
            </select>
          </label>
          <label><span class="erp-label">Fournisseur principal</span>
            <select class="erp-select" formControlName="fournisseurPrincipal" [disabled]="!suppliers.length">
              <option value="">Choisir un fournisseur</option>
              <option *ngFor="let s of suppliers" [value]="s.raisonSociale">{{ s.raisonSociale }}</option>
            </select>
          </label>
          <label><span class="erp-label">Stock</span><input class="erp-input" type="number" min="0" formControlName="stockActuel"></label>
          <label><span class="erp-label">Stock minimum</span><input class="erp-input" type="number" min="0" formControlName="stockMinimum"></label>
          <label><span class="erp-label">Stock maximum</span><input class="erp-input" type="number" min="0" formControlName="stockMaximum"></label>
          <label><span class="erp-label">Prix achat</span><input class="erp-input" type="number" min="0" formControlName="prixAchat"></label>
          <label><span class="erp-label">Prix vente</span><input class="erp-input" type="number" min="0" formControlName="prixVente"></label>
          <button class="erp-button-primary md:col-span-2 xl:col-span-3" [disabled]="form.invalid || saving || !suppliers.length">{{ saving ? 'Enregistrement...' : (editingId ? 'Mettre a jour' : 'Ajouter le produit') }}</button>
        </form>
      </div>

      <div class="erp-panel">
        <div class="mb-4 flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
          <div>
            <h3 class="text-lg font-black text-slate-950">Catalogue produits</h3>
            <p class="text-sm text-slate-500">{{ products.length }} produit(s) affiche(s)</p>
          </div>
          <div class="erp-toolbar w-full lg:w-auto">
            <input class="erp-input mt-0 min-w-0 flex-1 lg:w-80" placeholder="Rechercher reference, designation, categorie..." [formControl]="filters.controls.search">
            <select class="erp-select mt-0 min-w-0 lg:w-52" [formControl]="filters.controls.categoryId">
              <option [ngValue]="null">Toutes categories</option>
              <option *ngFor="let c of categories" [ngValue]="c.id">{{ c.nom }}</option>
            </select>
            <label class="flex min-h-9 items-center gap-2 rounded-md border border-slate-200 bg-slate-50 px-3 text-sm font-semibold text-slate-700">
              <input type="checkbox" [formControl]="filters.controls.lowStock">
              Sous seuil
            </label>
          </div>
        </div>

        <div class="mb-3 text-sm font-semibold text-slate-500" *ngIf="loading">Chargement du catalogue...</div>
        <div class="erp-table-wrap">
          <table class="erp-table">
            <thead><tr><th>Reference</th><th>Designation</th><th>Categorie</th><th>Fournisseur</th><th>Stock</th><th>Marge</th><th>Actions</th></tr></thead>
            <tbody>
              <tr *ngFor="let p of products">
                <td class="font-black text-slate-950">{{ p.reference }}</td>
                <td>{{ p.designation }}</td>
                <td>{{ p.categorie || '-' }}</td>
                <td>{{ p.fournisseurPrincipal || '-' }}</td>
                <td>
                  <span class="erp-badge" [class.border-red-200]="isLow(p)" [class.bg-red-50]="isLow(p)" [class.text-red-700]="isLow(p)" [class.border-emerald-200]="!isLow(p)" [class.bg-emerald-50]="!isLow(p)" [class.text-emerald-700]="!isLow(p)">
                    {{ p.stockActuel }} / {{ p.stockMinimum }}
                  </span>
                </td>
                <td>{{ margin(p) | number:'1.0-0' }} MAD</td>
                <td>
                  <div class="flex gap-2">
                    <button class="erp-button" (click)="edit(p)" *ngIf="canWrite">Editer</button>
                    <button class="erp-button-danger" (click)="deleteProduct(p.id)" *ngIf="canWrite">Supprimer</button>
                    <span *ngIf="!canWrite">Lecture seule</span>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <p class="erp-empty mt-4" *ngIf="!loading && !products.length">Aucun produit ne correspond aux filtres.</p>
      </div>
    </section>

  `
})
export class ProductsComponent implements OnInit {
  products: any[] = [];
  categories: any[] = [];
  brands: any[] = [];
  units: any[] = [];
  suppliers: any[] = [];
  loading = false;
  saving = false;
  formOpen = false;
  editingId: number | null = null;
  success = '';
  error = '';

  form = this.fb.group({
    reference: ['', Validators.required],
    designation: ['', Validators.required],
    categoryId: [null as number | null, Validators.required],
    marque: [''],
    unite: ['Piece'],
    fournisseurPrincipal: ['', Validators.required],
    stockActuel: [0, [Validators.min(0)]],
    stockMinimum: [0, [Validators.min(0)]],
    stockMaximum: [0, [Validators.min(0)]],
    prixAchat: [0, [Validators.min(0)]],
    prixVente: [0, [Validators.min(0)]]
  });
  filters = this.fb.group({
    search: [''],
    categoryId: [null as number | null],
    lowStock: [false]
  });

  constructor(private api: ApiService, private fb: FormBuilder, private auth: AuthService) {}

  get canWrite() {
    return this.auth.hasRole('ADMINISTRATEUR', 'RESPONSABLE_STOCK');
  }

  ngOnInit() {
    this.loadReferentials();
    this.loadSuppliers();
    this.filters.valueChanges.pipe(debounceTime(250)).subscribe(() => this.load());
    this.load();
  }

  loadReferentials() {
    this.api.referentials().subscribe(ref => {
      this.categories = ref.categories || [];
      this.brands = ref.marques || [];
      this.units = ref.unites || [];
      if (!this.form.value.categoryId && this.categories.length) this.form.patchValue({ categoryId: this.categories[0].id });
      if (!this.form.value.marque) this.form.patchValue({ marque: this.defaultBrand() });
    });
  }

  loadSuppliers() {
    this.api.suppliers().subscribe(items => {
      this.suppliers = items || [];
      if (!this.form.value.fournisseurPrincipal && this.suppliers.length) {
        this.form.patchValue({ fournisseurPrincipal: this.suppliers[0].raisonSociale });
      }
    });
  }

  load() {
    this.loading = true;
    this.clearMessages();
    const filterValue = this.filters.getRawValue();
    this.api.products({
      search: filterValue.search || undefined,
      categoryId: filterValue.categoryId,
      lowStock: !!filterValue.lowStock
    }).subscribe({
      next: products => {
        this.products = products;
        this.loading = false;
      },
      error: () => {
        this.error = 'Impossible de charger les produits.';
        this.loading = false;
      }
    });
  }

  saveProduct() {
    this.saving = true;
    this.clearMessages();
    const payload = this.form.getRawValue();
    const request = this.editingId ? this.api.updateProduct(this.editingId, payload) : this.api.addProduct(payload);
    request.subscribe({
      next: product => {
        this.products = this.editingId ? this.products.map(p => p.id === product.id ? product : p) : [product, ...this.products];
        this.success = this.editingId ? 'Produit mis a jour.' : 'Produit ajoute et enregistre dans PostgreSQL.';
        this.resetForm();
        this.formOpen = false;
        this.saving = false;
      },
      error: err => {
        this.error = err?.error?.message || 'Impossible d enregistrer le produit.';
        this.saving = false;
      }
    });
  }

  edit(product: any) {
    this.editingId = product.id;
    this.formOpen = true;
    this.form.patchValue({
      reference: product.reference,
      designation: product.designation,
      categoryId: product.categoryId,
      marque: product.marque || this.defaultBrand(),
      unite: product.unite || 'Piece',
      stockActuel: product.stockActuel || 0,
      stockMinimum: product.stockMinimum || 0,
      stockMaximum: product.stockMaximum || 0,
      prixAchat: product.prixAchat || 0,
      prixVente: product.prixVente || 0,
      fournisseurPrincipal: product.fournisseurPrincipal || ''
    });
  }

  deleteProduct(id: number) {
    this.clearMessages();
    this.api.deleteProduct(id).subscribe({
      next: () => {
        this.products = this.products.filter(p => p.id !== id);
        this.success = 'Produit supprime.';
      },
      error: err => this.error = err?.error?.message || 'Impossible de supprimer ce produit.'
    });
  }

  openCreate() {
    this.resetForm();
    this.formOpen = true;
  }

  closeForm() {
    this.formOpen = false;
    this.resetForm();
  }

  resetForm() {
    this.editingId = null;
    this.form.reset({ categoryId: this.categories[0]?.id ?? null, marque: this.defaultBrand(), unite: 'Piece', fournisseurPrincipal: this.suppliers[0]?.raisonSociale ?? '', stockActuel: 0, stockMinimum: 0, stockMaximum: 0, prixAchat: 0, prixVente: 0 });
  }

  isLow(product: any) {
    return Number(product.stockActuel || 0) <= Number(product.stockMinimum || 0);
  }

  margin(product: any) {
    return Number(product.prixVente || 0) - Number(product.prixAchat || 0);
  }

  private defaultBrand() {
    return this.brands.find(brand => brand.nom && brand.nom.toLowerCase() !== 'demo')?.nom || this.brands[0]?.nom || '';
  }

  private clearMessages() {
    this.success = '';
    this.error = '';
  }
}
