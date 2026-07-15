import { Component, OnInit } from '@angular/core';
import { DecimalPipe, NgClass, NgFor, NgIf } from '@angular/common';
import { FormArray, FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService, Client, Order, Product } from '../core/api.service';
import { displayLabel, nextStatusOptions, saleStatusOptions, statusTone } from '../core/display-labels';
import { ErpModalComponent } from '../shared/erp-modal.component';
import { ErpPaginationComponent } from '../shared/erp-pagination.component';
import { ReportExportDialogComponent } from '../shared/report-export-dialog.component';
import { OperationStatusDialogComponent } from '../shared/operation-status-dialog.component';

@Component({
  standalone: true,
  imports: [DecimalPipe, NgClass, NgFor, NgIf, FormsModule, ReactiveFormsModule, ErpModalComponent, ErpPaginationComponent, ReportExportDialogComponent, OperationStatusDialogComponent],
  template: `
    <div class="erp-section-head">
      <div>
        <span class="erp-kicker">Operations</span>
        <h2 class="erp-title">Ventes</h2>
        <p class="erp-subtitle">Creez des ventes avec lignes produit; le stock sort automatiquement au statut facturee ou livree.</p>
      </div>
      <div class="flex flex-wrap gap-2">
        <button class="erp-button" (click)="exportOpen=true">Exporter</button>
        <button class="erp-button-primary" (click)="openForm()" *ngIf="!formOpen">Nouvelle vente</button>
      </div>
    </div>

    <div class="mb-4 grid gap-3">
      <div class="erp-alert-success" *ngIf="success">{{ success }}</div>
      <div class="erp-alert-danger" *ngIf="error">{{ error }}</div>
    </div>

    <section class="grid gap-4">
      <app-erp-modal *ngIf="formOpen" title="Nouvelle vente" kicker="Opérations" subtitle="Ajoutez une ou plusieurs lignes; le total est calculé automatiquement." size="xl" (closeRequested)="closeForm()">
        <div class="erp-alert-danger mb-4" *ngIf="error">{{error}}</div>
        <form class="grid gap-4" [formGroup]="saleForm" (ngSubmit)="addSale()">
          <div class="grid gap-3 md:grid-cols-4">
            <label><span class="erp-label">Numero vente</span><input class="erp-input" placeholder="Ex: VTE-2026-001" formControlName="numero"></label>
            <label><span class="erp-label">Client</span>
              <select class="erp-select" formControlName="client">
                <option value="">Choisir un client</option>
                <option *ngFor="let client of clients" [value]="client.nomSociete">{{ client.nomSociete }}</option>
              </select>
            </label>
            <label><span class="erp-label">Statut vente</span>
              <select class="erp-select" formControlName="statut">
                <option *ngFor="let option of saleStatusOptions" [value]="option.value">{{ option.label }}</option>
              </select>
            </label>
            <label><span class="erp-label">Date vente</span><input class="erp-input" type="date" formControlName="date"></label>
          </div>

          <div class="grid gap-3" formArrayName="lignes">
            <div class="flex items-center justify-between gap-3">
              <strong class="text-sm text-slate-950">Lignes produits</strong>
              <small class="font-semibold text-slate-500">Le stock sort au statut facturee ou livree.</small>
            </div>
            <div class="grid gap-2 rounded-md border border-slate-200 bg-slate-50 p-3 xl:grid-cols-[1.4fr_.6fr_.7fr_.6fr_.5fr_auto]" *ngFor="let line of lignes.controls; let i = index" [formGroupName]="i">
              <label><span class="erp-label">Produit</span>
                <select class="erp-select" formControlName="productId" (change)="syncProduct(i)">
                  <option [ngValue]="null">Choisir produit</option>
                  <option *ngFor="let p of products" [ngValue]="p.id">{{ p.reference }} - {{ p.designation }} ({{ p.stockActuel }})</option>
                </select>
              </label>
              <label><span class="erp-label">Quantite</span><input class="erp-input" type="number" min="1" formControlName="quantite" placeholder="1"></label>
              <label><span class="erp-label">Prix vente</span><input class="erp-input" type="number" min="0" formControlName="prixUnitaire" placeholder="0"></label>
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
          <button class="erp-button-primary" [disabled]="saleForm.invalid || saving">Enregistrer vente</button>
        </form>
      </app-erp-modal>

      <div class="erp-panel">
        <div class="mb-4 flex items-center justify-between gap-3">
          <div>
            <h3 class="text-lg font-black text-slate-950">Commandes ventes</h3>
            <p class="text-sm text-slate-500">{{ sales.length }} vente(s)</p>
          </div>
          <button class="erp-button" (click)="load()">Actualiser</button>
        </div>
        <input class="erp-input mb-4 mt-0 max-w-md" [(ngModel)]="search" (ngModelChange)="page=0" placeholder="Rechercher numero, client ou statut...">
        <div class="erp-table-wrap">
          <table class="erp-table">
            <thead><tr><th>Numero</th><th>Client</th><th>Statut</th><th>Total</th><th>Stock</th><th>Lignes</th><th>Date</th><th>Actions</th></tr></thead>
            <tbody>
              <tr *ngFor="let row of displayedSales">
                <td class="font-black text-slate-950">{{ row.numero }}</td>
                <td>{{ row.client }}</td>
                <td><span class="erp-badge" [ngClass]="statusTone(row.statut)">{{ displayLabel(row.statut) }}</span></td>
                <td>{{ row.total | number:'1.0-0' }} MAD</td>
                <td>{{ row.stockApplied ? 'Applique' : '-' }}</td>
                <td>
                  <div class="text-xs" *ngFor="let l of row.lignes || []">{{ l.reference }} x {{ l.quantite }} = {{ l.totalLigne | number:'1.0-0' }} MAD</div>
                  <span *ngIf="!row.lignes?.length">-</span>
                </td>
                <td>{{ row.date }}</td>
                <td><div class="flex flex-wrap gap-2"><button class="erp-button" (click)="downloadDocument(row)">Bon PDF</button><button class="erp-button-primary" *ngIf="nextStatuses(row).length" (click)="openProgress(row)">Faire progresser</button></div></td>
              </tr>
            </tbody>
          </table>
        </div>
        <p class="erp-empty mt-4" *ngIf="!sales.length">Aucune vente enregistree.</p>
        <app-erp-pagination [page]="page" [pageSize]="pageSize" [totalPages]="salePages" [totalElements]="filteredSales.length" label="vente(s)" (pageChange)="page=$event" (pageSizeChange)="pageSize=$event;page=0"></app-erp-pagination>
      </div>
    </section>
    <app-report-export-dialog *ngIf="exportOpen" type="sales" [partners]="clientNames" partnerLabel="Client" [statuses]="saleStatusOptions" (closed)="exportOpen=false"></app-report-export-dialog>
    <app-operation-status-dialog *ngIf="progressingSale" entityLabel="la vente" [currentStatus]="progressingSale.statut" [options]="nextStatuses(progressingSale)" [warning]="progressingSale.stockApplied ? '' : 'Cette étape retirera les quantités de la vente du stock.'" [saving]="statusSaving" [error]="statusError" (closed)="closeProgress()" (submitted)="progressSale($event)"></app-operation-status-dialog>
  `
})
export class SalesComponent implements OnInit {
  saleStatusOptions = saleStatusOptions;
  displayLabel = displayLabel;
  statusTone = statusTone;
  sales: Order[] = [];
  products: Product[] = [];
  clients: Client[] = [];
  formOpen = false;
  exportOpen = false;
  progressingSale: Order | null = null;
  statusSaving = false;
  statusError = '';
  search = '';
  page = 0;
  pageSize = 20;
  get filteredSales() { const q=this.search.toLowerCase(); return this.sales.filter(s=>[s.numero,s.client,s.statut].some(v=>String(v||'').toLowerCase().includes(q))); }
  get displayedSales() { return this.filteredSales.slice(this.page*this.pageSize,this.page*this.pageSize+this.pageSize); }
  get salePages() { return Math.max(1,Math.ceil(this.filteredSales.length/this.pageSize)); }
  get clientNames() { return this.clients.map(c => c.nomSociete); }
  saving = false;
  success = '';
  error = '';

  saleForm = this.fb.group({
    numero: [''],
    client: ['', Validators.required],
    statut: ['EN_PREPARATION'],
    date: [this.today()],
    lignes: this.fb.array([this.newLine()])
  });

  constructor(private api: ApiService, private fb: FormBuilder) {}

  ngOnInit() {
    this.load();
  }

  get lignes() {
    return this.saleForm.get('lignes') as FormArray;
  }

  load() {
    this.api.sales().subscribe({
      next: items => this.sales = items,
      error: () => this.error = 'Impossible de charger les ventes.'
    });
    this.api.products().subscribe(items => this.products = items);
    this.api.clients().subscribe(items => {
      this.clients = items;
      if (!this.saleForm.value.client && items.length) {
        this.saleForm.patchValue({ client: items[0].nomSociete });
      }
    });
  }

  nextStatuses(row: Order) { return nextStatusOptions('sales', row.statut); }

  openProgress(row: Order) {
    this.progressingSale = row;
    this.statusError = '';
  }

  closeProgress() {
    if (this.statusSaving) return;
    this.progressingSale = null;
    this.statusError = '';
  }

  progressSale(statut: string) {
    if (!this.progressingSale || this.statusSaving) return;
    this.statusSaving = true;
    this.statusError = '';
    this.api.updateSaleStatus(this.progressingSale.id, statut).subscribe({
      next: updated => {
        this.sales = this.sales.map(row => row.id === updated.id ? updated : row);
        this.statusSaving = false;
        this.progressingSale = null;
        this.success = `Vente ${updated.numero} mise à jour.`;
      },
      error: err => {
        this.statusSaving = false;
        this.statusError = err?.error?.message || 'Impossible de changer le statut de la vente.';
      }
    });
  }

  openForm() {
    this.formOpen = true;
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
    if (product) group.patchValue({ designation: product.designation, prixUnitaire: product.prixVente || 0 });
  }

  total() {
    return this.lignes.controls.reduce((sum, control) => {
      const v = control.value;
      const base = Number(v.quantite || 0) * Number(v.prixUnitaire || 0);
      const afterDiscount = Math.max(0, base - Number(v.remise || 0));
      return sum + afterDiscount + (afterDiscount * Number(v.tva || 0) / 100);
    }, 0);
  }

  addSale() {
    this.saving = true;
    this.clearMessages();
    const payload = { ...this.saleForm.getRawValue(), total: this.total() };
    this.api.addSale(payload).subscribe({
      next: sale => {
        this.sales = [sale, ...this.sales];
        this.success = 'Vente ajoutee.';
        this.saving = false;
        this.saleForm.markAsPristine();
        this.closeForm();
        this.load();
      },
      error: err => {
        this.error = err?.error?.message || 'Impossible d ajouter la vente.';
        this.saving = false;
      }
    });
  }

  closeForm() {
    if (this.saleForm.dirty && !confirm('Abandonner les modifications ?')) return;
    this.formOpen = false;
    this.saleForm.reset({ numero: '', client: this.clients[0]?.nomSociete ?? '', statut: 'EN_PREPARATION', date: this.today() });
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

  downloadDocument(row: Order) {
    this.api.downloadDocument('sale', row.id).subscribe({ next: blob => this.saveBlob(blob, `vente-${row.numero}.pdf`), error: () => this.error = 'Impossible de generer le bon de livraison.' });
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
