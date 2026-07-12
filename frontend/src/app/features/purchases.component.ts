import { Component, OnInit } from '@angular/core';
import { DecimalPipe, NgClass, NgFor, NgIf } from '@angular/common';
import { FormArray, FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService, Order, Product } from '../core/api.service';
import { displayLabel, purchaseStatusOptions, statusTone } from '../core/display-labels';
import { AuthService } from '../core/auth.service';

@Component({
  standalone: true,
  imports: [DecimalPipe, NgClass, NgFor, NgIf, ReactiveFormsModule],
  template: `
    <div class="erp-section-head">
      <div>
        <span class="erp-kicker">Operations</span>
        <h2 class="erp-title">Achats</h2>
        <p class="erp-subtitle">Creez des achats avec lignes produit; le stock entre automatiquement au statut receptionnee.</p>
      </div>
      <div class="flex flex-wrap gap-2">
        <button class="erp-button" (click)="downloadReport('csv')">CSV</button>
        <button class="erp-button" (click)="downloadReport('xlsx')">Excel</button>
        <button class="erp-button" (click)="downloadReport('pdf')">PDF</button>
        <button class="erp-button-primary" (click)="formOpen = true" *ngIf="!formOpen && canWrite">Nouvel achat</button>
      </div>
    </div>

    <div class="mb-4 grid gap-3">
      <div class="erp-alert-success" *ngIf="success">{{ success }}</div>
      <div class="erp-alert-danger" *ngIf="error">{{ error }}</div>
    </div>

    <section class="grid gap-4">
      <div class="erp-panel fixed inset-x-4 top-8 z-50 max-h-[90vh] overflow-auto shadow-2xl md:inset-x-[10vw]" *ngIf="formOpen && canWrite" role="dialog" aria-modal="true">
        <div class="mb-4 flex items-start justify-between gap-3">
          <div>
            <h3 class="text-lg font-black text-slate-950">Nouvel achat</h3>
            <p class="mt-1 text-sm text-slate-500">Utilisez le statut receptionnee pour alimenter automatiquement le stock.</p>
          </div>
          <button class="erp-button" (click)="closeForm()">Fermer</button>
        </div>
        <form class="grid gap-4" [formGroup]="purchaseForm" (ngSubmit)="addPurchase()">
          <div class="grid gap-3 md:grid-cols-4">
            <label><span class="erp-label">Numero achat</span><input class="erp-input" placeholder="Ex: ACH-2026-001" formControlName="numero"></label>
            <label><span class="erp-label">Fournisseur</span>
              <select class="erp-select" formControlName="fournisseur" [disabled]="!suppliers.length" (change)="syncSupplierInfo()">
                <option value="">Choisir un fournisseur</option>
                <option *ngFor="let s of suppliers" [value]="s.raisonSociale">{{ s.raisonSociale }}</option>
              </select>
            </label>
            <label><span class="erp-label">Statut achat</span>
              <select class="erp-select" formControlName="statut">
                <option *ngFor="let option of purchaseStatusOptions" [value]="option.value">{{ option.label }}</option>
              </select>
            </label>
            <label><span class="erp-label">Date achat</span><input class="erp-input" type="date" formControlName="date"></label>
          </div>

          <div class="grid gap-3 rounded-md border border-slate-200 bg-slate-50 p-3 md:grid-cols-3" *ngIf="selectedSupplier">
            <div><span class="erp-label">Telephone fournisseur</span><strong>{{ selectedSupplier.telephone || '-' }}</strong></div>
            <div><span class="erp-label">Email fournisseur</span><strong>{{ selectedSupplier.email || '-' }}</strong></div>
            <div><span class="erp-label">Ville</span><strong>{{ selectedSupplier.ville || '-' }}</strong></div>
          </div>

          <div class="grid gap-3" formArrayName="lignes">
            <div class="flex items-center justify-between gap-3">
              <strong class="text-sm text-slate-950">Lignes produits</strong>
              <small class="font-semibold text-slate-500">Le total est calcule automatiquement.</small>
            </div>
            <div class="grid gap-2 rounded-md border border-slate-200 bg-slate-50 p-3 xl:grid-cols-[1.4fr_.6fr_.7fr_.6fr_.5fr_auto]" *ngFor="let line of lignes.controls; let i = index" [formGroupName]="i">
              <label><span class="erp-label">Produit</span>
                <select class="erp-select" formControlName="productId" (change)="syncProduct(i)">
                  <option [ngValue]="null">Choisir produit</option>
                  <option *ngFor="let p of products" [ngValue]="p.id">{{ p.reference }} - {{ p.designation }}</option>
                </select>
              </label>
              <label><span class="erp-label">Quantite</span><input class="erp-input" type="number" min="1" formControlName="quantite" placeholder="1"></label>
              <label><span class="erp-label">Prix achat</span><input class="erp-input" type="number" min="0" formControlName="prixUnitaire" placeholder="0"></label>
              <label><span class="erp-label">Remise</span><input class="erp-input" type="number" min="0" formControlName="remise" placeholder="0"></label>
              <label><span class="erp-label">TVA %</span><input class="erp-input" type="number" min="0" formControlName="tva" placeholder="20"></label>
              <div class="flex items-end">
                <button class="erp-button-danger w-full" type="button" (click)="removeLine(i)" [disabled]="lignes.length === 1">Retirer</button>
              </div>
            </div>
          </div>

          <div class="flex flex-col gap-3 md:flex-row md:items-center md:justify-between">
            <button class="erp-button" type="button" (click)="addLine()">Ajouter une ligne</button>
            <strong class="text-xl text-slate-950">Total: {{ total() | number:'1.2-2' }} MAD</strong>
          </div>
          <button class="erp-button-primary" [disabled]="purchaseForm.invalid || !suppliers.length || saving">Enregistrer achat</button>
        </form>
      </div>

      <div class="erp-panel">
        <div class="mb-4 flex items-center justify-between gap-3">
          <div>
            <h3 class="text-lg font-black text-slate-950">Commandes achats</h3>
            <p class="text-sm text-slate-500">{{ purchases.length }} achat(s)</p>
          </div>
          <button class="erp-button" (click)="load()">Actualiser</button>
        </div>
        <div class="erp-table-wrap">
          <table class="erp-table">
            <thead><tr><th>Numero</th><th>Fournisseur</th><th>Statut</th><th>Total</th><th>Stock</th><th>Lignes</th><th>Date</th><th>Document</th></tr></thead>
            <tbody>
              <tr *ngFor="let row of purchases">
                <td class="font-black text-slate-950">{{ row.numero }}</td>
                <td>{{ row.fournisseur }}</td>
                <td><span class="erp-badge" [ngClass]="statusTone(row.statut)">{{ displayLabel(row.statut) }}</span></td>
                <td>{{ row.total | number:'1.0-0' }} MAD</td>
                <td>{{ row.stockApplied ? 'Applique' : '-' }}</td>
                <td>
                  <div class="text-xs" *ngFor="let l of row.lignes || []">{{ l.reference }} x {{ l.quantite }} = {{ l.totalLigne | number:'1.0-0' }} MAD</div>
                  <span *ngIf="!row.lignes?.length">-</span>
                </td>
                <td>{{ row.date }}</td>
                <td><button class="erp-button" (click)="downloadDocument(row)">Bon PDF</button></td>
              </tr>
            </tbody>
          </table>
        </div>
        <p class="erp-empty mt-4" *ngIf="!purchases.length">Aucun achat enregistre.</p>
      </div>
    </section>
  `
})
export class PurchasesComponent implements OnInit {
  purchaseStatusOptions = purchaseStatusOptions;
  displayLabel = displayLabel;
  statusTone = statusTone;
  purchases: Order[] = [];
  suppliers: any[] = [];
  selectedSupplier: any;
  products: Product[] = [];
  formOpen = false;
  saving = false;
  success = '';
  error = '';

  purchaseForm = this.fb.group({
    numero: [''],
    fournisseur: ['', Validators.required],
    statut: ['COMMANDEE'],
    date: [this.today()],
    lignes: this.fb.array([this.newLine()])
  });

  constructor(private api: ApiService, private fb: FormBuilder, private auth: AuthService) {}

  get canWrite() {
    return this.auth.hasRole('ADMINISTRATEUR');
  }

  ngOnInit() {
    this.load();
  }

  get lignes() {
    return this.purchaseForm.get('lignes') as FormArray;
  }

  load() {
    this.api.purchases().subscribe({
      next: items => this.purchases = items,
      error: () => this.error = 'Impossible de charger les achats.'
    });
    this.api.suppliers().subscribe(items => {
      this.suppliers = items;
      if (!this.purchaseForm.value.fournisseur && this.suppliers.length) {
        this.purchaseForm.patchValue({ fournisseur: this.suppliers[0].raisonSociale });
      }
      this.syncSupplierInfo();
    });
    this.api.products().subscribe(items => this.products = items);
  }

  addLine() {
    this.lignes.push(this.newLine());
  }

  removeLine(index: number) {
    this.lignes.removeAt(index);
  }

  syncProduct(index: number) {
    const group = this.lignes.at(index);
    const product = this.products.find(p => p.id === Number(group.value.productId));
    if (product) group.patchValue({ designation: product.designation, prixUnitaire: product.prixAchat || 0 });
  }

  syncSupplierInfo() {
    this.selectedSupplier = this.suppliers.find(s => s.raisonSociale === this.purchaseForm.value.fournisseur);
  }

  total() {
    return this.lignes.controls.reduce((sum, control) => {
      const v = control.value;
      const base = Number(v.quantite || 0) * Number(v.prixUnitaire || 0);
      const afterDiscount = Math.max(0, base - Number(v.remise || 0));
      return sum + afterDiscount + (afterDiscount * Number(v.tva || 0) / 100);
    }, 0);
  }

  addPurchase() {
    this.saving = true;
    this.clearMessages();
    const payload = { ...this.purchaseForm.getRawValue(), total: this.total() };
    this.api.addPurchase(payload).subscribe({
      next: purchase => {
        this.purchases = [purchase, ...this.purchases];
        this.success = 'Achat ajoute.';
        this.saving = false;
        this.closeForm();
        this.load();
      },
      error: err => {
        this.error = err?.error?.message || 'Impossible d ajouter l achat.';
        this.saving = false;
      }
    });
  }

  closeForm() {
    this.formOpen = false;
    this.purchaseForm.reset({ numero: '', fournisseur: this.suppliers[0]?.raisonSociale ?? '', statut: 'COMMANDEE', date: this.today() });
    this.lignes.clear();
    this.lignes.push(this.newLine());
  }

  private newLine() {
    return this.fb.group({
      productId: [null as number | null, Validators.required],
      designation: [''],
      quantite: [1, [Validators.required, Validators.min(1)]],
      prixUnitaire: [0, [Validators.required, Validators.min(0)]],
      remise: [0, [Validators.min(0)]],
      tva: [20, [Validators.min(0)]]
    });
  }

  private today() {
    return new Date().toISOString().slice(0, 10);
  }

  private clearMessages() {
    this.success = '';
    this.error = '';
  }

  downloadReport(format: 'csv' | 'xlsx' | 'pdf') {
    this.clearMessages();
    this.api.downloadReport('purchases', format).subscribe({
      next: blob => this.saveBlob(blob, `rapport-purchases.${format}`),
      error: () => this.error = 'Impossible de telecharger le rapport achats.'
    });
  }

  downloadDocument(row: Order) {
    this.api.downloadDocument('purchase', row.id).subscribe({ next: blob => this.saveBlob(blob, `achat-${row.numero}.pdf`), error: () => this.error = 'Impossible de generer le bon de commande.' });
  }

  private saveBlob(blob: Blob, filename: string) {
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = filename;
    link.click();
    URL.revokeObjectURL(url);
  }
}
