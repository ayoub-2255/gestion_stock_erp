import { Component, OnInit } from '@angular/core';
import { NgFor, NgIf } from '@angular/common';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService, Order, Supplier } from '../core/api.service';

@Component({
  standalone: true,
  imports: [NgFor, NgIf, FormsModule, ReactiveFormsModule],
  template: `
    <div class="erp-section-head">
      <div>
        <span class="erp-kicker">Catalogue</span>
        <h2 class="erp-title">Fournisseurs</h2>
        <p class="erp-subtitle">Centralisez les fournisseurs utilises par les achats et les fiches produits.</p>
      </div>
      <button class="erp-button-primary" (click)="openCreate()" *ngIf="!formOpen">Ajouter fournisseur</button>
    </div>

    <div class="mb-4 grid gap-3">
      <div class="erp-alert-success" *ngIf="success">{{ success }}</div>
      <div class="erp-alert-danger" *ngIf="error">{{ error }}</div>
    </div>

    <section class="grid gap-4">
      <div class="erp-panel fixed inset-x-4 top-8 z-50 max-h-[90vh] overflow-auto shadow-2xl md:inset-x-[15vw]" *ngIf="formOpen" role="dialog" aria-modal="true">
        <div class="mb-4 flex items-start justify-between gap-3">
          <div>
            <h3 class="text-lg font-black text-slate-950">{{ editingId ? 'Modifier fournisseur' : 'Nouveau fournisseur' }}</h3>
            <p class="mt-1 text-sm text-slate-500">Renseignez les coordonnees essentielles pour les operations d achat.</p>
          </div>
          <button class="erp-button" (click)="closeForm()">Fermer</button>
        </div>
        <form class="grid gap-3 md:grid-cols-2 xl:grid-cols-3" [formGroup]="supplierForm" (ngSubmit)="saveSupplier()">
          <input class="erp-input mt-0 md:col-span-2 xl:col-span-3" placeholder="Raison sociale" formControlName="raisonSociale">
          <input class="erp-input mt-0" placeholder="ICE" formControlName="ice">
          <input class="erp-input mt-0" placeholder="Pays" formControlName="pays">
          <input class="erp-input mt-0" placeholder="Ville" formControlName="ville">
          <label><span class="erp-label">Telephone</span><input class="erp-input" placeholder="Ex: +212 600 000 000" formControlName="telephone"></label>
          <label><span class="erp-label">Email</span><input class="erp-input" placeholder="contact@societe.ma" formControlName="email"></label>
          <input class="erp-input mt-0" placeholder="Adresse" formControlName="adresse">
          <button class="erp-button-primary md:col-span-2 xl:col-span-3" [disabled]="supplierForm.invalid || saving">
            {{ saving ? 'Enregistrement...' : (editingId ? 'Mettre a jour' : 'Ajouter fournisseur') }}
          </button>
        </form>
      </div>

      <div class="erp-panel">
        <div class="mb-4 flex items-center justify-between gap-3">
          <div>
            <h3 class="text-lg font-black text-slate-950">Liste fournisseurs</h3>
            <p class="text-sm text-slate-500">{{ suppliers.length }} fournisseur(s)</p>
          </div>
          <button class="erp-button" (click)="load()">Actualiser</button>
        </div>
        <input class="erp-input mb-4 mt-0 max-w-md" [(ngModel)]="search" (ngModelChange)="page=0" placeholder="Rechercher un fournisseur...">
        <div class="erp-table-wrap">
          <table class="erp-table">
            <thead><tr><th>Raison sociale</th><th>ICE</th><th>Pays</th><th>Ville</th><th>Telephone</th><th>Actions</th></tr></thead>
            <tbody>
              <tr *ngFor="let s of displayedSuppliers">
                <td class="font-black text-slate-950">{{ s.raisonSociale }}</td>
                <td>{{ s.ice || '-' }}</td>
                <td>{{ s.pays || '-' }}</td>
                <td>{{ s.ville || '-' }}</td>
                <td>{{ s.telephone || '-' }}</td>
                <td>
                  <div class="flex gap-2">
                    <button class="erp-button" (click)="showDetails(s)">Fiche</button>
                    <button class="erp-button" (click)="edit(s)">Editer</button>
                    <button class="erp-button" (click)="downloadDocument(s)">PDF</button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <p class="erp-empty mt-4" *ngIf="!suppliers.length">Aucun fournisseur enregistre.</p>
        <div class="mt-4 flex justify-end gap-2"><button class="erp-button" [disabled]="page===0" (click)="page=page-1">Precedent</button><span class="px-3 py-2">{{page+1}} / {{supplierPages}}</span><button class="erp-button" [disabled]="page+1>=supplierPages" (click)="page=page+1">Suivant</button></div>
      </div>

      <div class="erp-panel" *ngIf="selectedSupplier">
        <div class="mb-4 flex items-start justify-between gap-3">
          <div>
            <h3 class="text-lg font-black text-slate-950">Fiche fournisseur</h3>
            <p class="text-sm text-slate-500">{{ selectedSupplier.raisonSociale }}</p>
          </div>
          <button class="erp-button" (click)="selectedSupplier = null">Fermer</button>
        </div>
        <div class="grid gap-3 md:grid-cols-4">
          <div class="rounded-md border border-slate-200 bg-slate-50 p-3"><span class="erp-label">Telephone</span><strong>{{ selectedSupplier.telephone || '-' }}</strong></div>
          <div class="rounded-md border border-slate-200 bg-slate-50 p-3"><span class="erp-label">Email</span><strong>{{ selectedSupplier.email || '-' }}</strong></div>
          <div class="rounded-md border border-slate-200 bg-slate-50 p-3"><span class="erp-label">Ville</span><strong>{{ selectedSupplier.ville || '-' }}</strong></div>
          <div class="rounded-md border border-slate-200 bg-slate-50 p-3"><span class="erp-label">Total achats</span><strong>{{ selectedSupplier.totalAchats || 0 }} MAD</strong></div>
        </div>
        <label class="erp-label mt-4">Logo fournisseur<input class="erp-input max-w-md" type="file" accept="image/jpeg,image/png,image/webp" (change)="uploadLogo($event)"></label>
        <h4 class="mt-4 text-sm font-black text-slate-950">Dernieres commandes</h4>
        <div class="mt-2 grid gap-2">
          <div class="rounded-md border border-slate-200 p-3 text-sm" *ngFor="let order of selectedSupplier.dernieresCommandes || []">
            <strong>{{ order.numero }}</strong> - {{ order.statut }} - {{ order.total }} MAD
          </div>
          <p class="erp-empty" *ngIf="!selectedSupplier.dernieresCommandes?.length">Aucune commande fournisseur.</p>
        </div>
      </div>
    </section>
  `
})
export class SuppliersComponent implements OnInit {
  suppliers: Supplier[] = [];
  selectedSupplier: (Supplier & { totalAchats?: number; dernieresCommandes?: Order[] }) | null = null;
  formOpen = false;
  saving = false;
  editingId: number | null = null;
  success = '';
  error = '';
  search = '';
  page = 0;
  get filteredSuppliers() { const q=this.search.toLowerCase(); return this.suppliers.filter(s => [s.raisonSociale,s.ice,s.email,s.ville].some(v => String(v||'').toLowerCase().includes(q))); }
  get displayedSuppliers() { return this.filteredSuppliers.slice(this.page*20,this.page*20+20); }
  get supplierPages() { return Math.max(1,Math.ceil(this.filteredSuppliers.length/20)); }

  downloadDocument(supplier: Supplier) {
    this.api.downloadDocument('supplier', supplier.id).subscribe({next: blob => { const url=URL.createObjectURL(blob); const a=document.createElement('a'); a.href=url; a.download=`fournisseur-${supplier.id}.pdf`; a.click(); URL.revokeObjectURL(url); }, error: () => this.error='PDF fournisseur indisponible.'});
  }

  uploadLogo(event: Event) {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (!file || !this.selectedSupplier) return;
    this.api.uploadMedia('supplier', this.selectedSupplier.id, file).subscribe({next: response => { if (this.selectedSupplier) this.selectedSupplier.logoPath = response.path; this.success = 'Logo fournisseur mis a jour.'; }, error: err => this.error = err?.error?.message || 'Envoi du logo impossible.'});
  }

  supplierForm = this.fb.group({
    raisonSociale: ['', Validators.required],
    ice: [''],
    pays: ['Maroc'],
    ville: [''],
    telephone: ['', [Validators.pattern(/^[+0-9 .-]{6,20}$/)]],
    email: ['', [Validators.email]],
    adresse: ['']
  });

  constructor(private api: ApiService, private fb: FormBuilder) {}

  ngOnInit() {
    this.load();
  }

  load() {
    this.clearMessages();
    this.api.suppliers().subscribe({
      next: suppliers => this.suppliers = suppliers,
      error: () => this.error = 'Impossible de charger les fournisseurs.'
    });
  }

  openCreate() {
    this.editingId = null;
    this.supplierForm.reset({ raisonSociale: '', ice: '', pays: 'Maroc', ville: '', telephone: '', email: '', adresse: '' });
    this.formOpen = true;
  }

  edit(supplier: any) {
    this.editingId = supplier.id;
    this.formOpen = true;
    this.supplierForm.patchValue({
      raisonSociale: supplier.raisonSociale,
      ice: supplier.ice || '',
      pays: supplier.pays || 'Maroc',
      ville: supplier.ville || '',
      telephone: supplier.telephone || '',
      email: supplier.email || '',
      adresse: supplier.adresse || ''
    });
  }

  showDetails(supplier: Supplier) {
    this.api.supplierDetails(supplier.id).subscribe({
      next: details => this.selectedSupplier = details,
      error: err => this.error = err?.error?.message || 'Impossible de charger la fiche fournisseur.'
    });
  }

  saveSupplier() {
    this.saving = true;
    this.clearMessages();
    const payload = this.supplierForm.getRawValue();
    const request = this.editingId ? this.api.updateSupplier(this.editingId, payload) : this.api.addSupplier(payload);
    request.subscribe({
      next: supplier => {
        this.suppliers = this.editingId
          ? this.suppliers.map(s => s.id === supplier.id ? supplier : s)
          : [...this.suppliers, supplier].sort((a, b) => a.raisonSociale.localeCompare(b.raisonSociale));
        this.success = this.editingId ? 'Fournisseur mis a jour.' : 'Fournisseur ajoute.';
        this.saving = false;
        this.closeForm();
      },
      error: err => {
        this.error = err?.error?.message || 'Impossible d enregistrer le fournisseur.';
        this.saving = false;
      }
    });
  }

  closeForm() {
    this.formOpen = false;
    this.editingId = null;
    this.supplierForm.reset({ raisonSociale: '', ice: '', pays: 'Maroc', ville: '', telephone: '', email: '', adresse: '' });
  }

  private clearMessages() {
    this.success = '';
    this.error = '';
  }
}
