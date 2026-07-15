import { Component, OnInit } from '@angular/core';
import { DecimalPipe, NgClass, NgFor, NgIf } from '@angular/common';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService, Client, Order, Payment, Supplier } from '../core/api.service';
import { displayLabel, nextStatusOptions, paymentStatusOptions, paymentTypeOptions, statusTone } from '../core/display-labels';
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
        <h2 class="erp-title">Finance</h2>
        <p class="erp-subtitle">Consultez les paiements et ajoutez une operation financiere au besoin.</p>
      </div>
      <div class="flex gap-2"><button class="erp-button" (click)="exportOpen=true">Exporter</button><button class="erp-button-primary" (click)="formOpen = true" *ngIf="!formOpen">Nouveau paiement</button></div>
    </div>

    <div class="mb-4 grid gap-3">
      <div class="erp-alert-success" *ngIf="success">{{ success }}</div>
      <div class="erp-alert-danger" *ngIf="error">{{ error }}</div>
    </div>

    <section class="grid gap-4">
      <app-erp-modal *ngIf="formOpen" title="Nouveau paiement" kicker="Finance" subtitle="Enregistrez un encaissement ou un décaissement." size="lg" (closeRequested)="closeForm()">
        <form class="grid gap-3 md:grid-cols-2 xl:grid-cols-4" [formGroup]="paymentForm" (ngSubmit)="addPayment()">
          <label><span class="erp-label">Reference</span><input class="erp-input" placeholder="Auto si vide" formControlName="reference"></label>
          <label><span class="erp-label">Type</span>
            <select class="erp-select" formControlName="type" (change)="syncPaymentType()">
              <option *ngFor="let option of paymentTypeOptions" [value]="option.value">{{ option.label }}</option>
            </select>
          </label>
          <label><span class="erp-label">Partenaire</span>
            <select class="erp-select" formControlName="partnerName">
              <option value="">Choisir</option>
              <option *ngFor="let partner of partners()" [value]="partner">{{ partner }}</option>
            </select>
          </label>
          <label><span class="erp-label">Commande liee</span>
            <select class="erp-select" formControlName="orderId">
              <option [ngValue]="null">Aucune commande</option>
              <option *ngFor="let order of orders()" [ngValue]="order.id">{{ order.numero }} - {{ order.total | number:'1.0-0' }} MAD</option>
            </select>
          </label>
          <label><span class="erp-label">Montant MAD</span><input class="erp-input" type="number" min="1" placeholder="Montant MAD" formControlName="montant"></label>
          <label><span class="erp-label">Statut</span>
            <select class="erp-select" formControlName="statut">
              <option *ngFor="let option of paymentStatusOptions" [value]="option.value">{{ option.label }}</option>
            </select>
          </label>
          <label><span class="erp-label">Date</span><input class="erp-input" type="date" formControlName="date"></label>
          <button class="erp-button-primary md:col-span-2 xl:col-span-4" [disabled]="paymentForm.invalid">Ajouter paiement</button>
        </form>
      </app-erp-modal>

      <div class="erp-panel">
        <div class="mb-4 flex items-center justify-between gap-3">
          <div>
            <h3 class="text-lg font-black text-slate-950">Paiements</h3>
            <p class="text-sm text-slate-500">{{ payments.length }} paiement(s)</p>
          </div>
          <button class="erp-button" (click)="load()">Actualiser</button>
        </div>
        <input class="erp-input mb-4 mt-0 max-w-md" [(ngModel)]="search" (ngModelChange)="page=0" placeholder="Rechercher reference, partenaire ou statut..."><div class="erp-table-wrap">
          <table class="erp-table">
            <thead><tr><th>Reference</th><th>Type</th><th>Partenaire</th><th>Commande</th><th>Date</th><th>Montant</th><th>Statut</th><th>Action</th></tr></thead>
            <tbody>
            <tr *ngFor="let p of displayedPayments">
                <td class="font-black text-slate-950">{{ p.reference }}</td>
                <td>{{ displayLabel(p.type) }}</td>
                <td>{{ p.partnerName || '-' }}</td>
                <td>{{ p.orderType || '-' }} {{ p.orderId || '' }}</td>
                <td>{{p.date||'-'}}</td>
                <td>{{ p.montant | number:'1.0-0' }} MAD</td>
                <td><span class="erp-badge" [ngClass]="statusTone(p.statut)">{{ displayLabel(p.statut) }}</span></td>
                <td><button class="erp-button-primary" *ngIf="nextStatuses(p).length" (click)="openProgress(p)">Faire progresser</button></td>
              </tr>
            </tbody>
          </table>
        </div>
        <app-erp-pagination [page]="page" [pageSize]="pageSize" [totalPages]="paymentPages" [totalElements]="filteredPayments.length" label="paiement(s)" (pageChange)="page=$event" (pageSizeChange)="pageSize=$event;page=0"></app-erp-pagination>
        <p class="erp-empty mt-4" *ngIf="!payments.length">Aucun paiement enregistre.</p>
      </div>
    </section>
    <app-report-export-dialog *ngIf="exportOpen" type="payments" [partners]="allPartnerNames" [statuses]="paymentStatusOptions" (closed)="exportOpen=false"></app-report-export-dialog>
    <app-operation-status-dialog *ngIf="progressingPayment" entityLabel="le paiement" [currentStatus]="progressingPayment.statut" [options]="nextStatuses(progressingPayment)" [saving]="statusSaving" [error]="statusError" (closed)="closeProgress()" (submitted)="progressPayment($event)"></app-operation-status-dialog>
  `
})
export class FinanceComponent implements OnInit {
  paymentTypeOptions = paymentTypeOptions;
  paymentStatusOptions = paymentStatusOptions;
  displayLabel = displayLabel;
  statusTone = statusTone;
  payments: Payment[] = [];
  clients: Client[] = [];
  suppliers: Supplier[] = [];
  sales: Order[] = [];
  purchases: Order[] = [];
  formOpen = false;
  exportOpen = false;
  progressingPayment: Payment | null = null;
  statusSaving = false;
  statusError = '';
  search = '';
  page = 0;
  pageSize = 20;
  get filteredPayments() { const q=this.search.toLowerCase(); return this.payments.filter(p=>[p.reference,p.partnerName,p.statut,p.type].some(v=>String(v||'').toLowerCase().includes(q))); }
  get displayedPayments() { return this.filteredPayments.slice(this.page*this.pageSize,this.page*this.pageSize+this.pageSize); }
  get paymentPages() { return Math.max(1,Math.ceil(this.filteredPayments.length/this.pageSize)); }
  get allPartnerNames() { return [...new Set([...this.clients.map(c=>c.nomSociete),...this.suppliers.map(s=>s.raisonSociale)])]; }
  success = '';
  error = '';

  paymentForm = this.fb.group({
    reference: [''],
    type: ['ENCAISSEMENT'],
    partnerType: ['CLIENT'],
    partnerName: ['', Validators.required],
    orderType: ['SALE'],
    orderId: [null as number | null],
    montant: [0, [Validators.required, Validators.min(1)]],
    statut: ['EN_ATTENTE'],
    date: [this.today()]
  });

  constructor(private api: ApiService, private fb: FormBuilder) {}

  ngOnInit() {
    this.load();
  }

  load() {
    this.api.payments().subscribe({
      next: items => this.payments = items,
      error: () => this.error = 'Impossible de charger les paiements.'
    });
    this.api.clients().subscribe(items => {
      this.clients = items;
      if (!this.paymentForm.value.partnerName && this.paymentForm.value.type === 'ENCAISSEMENT' && items.length) {
        this.paymentForm.patchValue({ partnerName: items[0].nomSociete });
      }
    });
    this.api.suppliers().subscribe(items => this.suppliers = items);
    this.api.sales().subscribe(items => this.sales = items);
    this.api.purchases().subscribe(items => this.purchases = items);
  }

  nextStatuses(payment: Payment) { return nextStatusOptions('payments', payment.statut); }

  openProgress(payment: Payment) {
    this.progressingPayment = payment;
    this.statusError = '';
  }

  closeProgress() {
    if (this.statusSaving) return;
    this.progressingPayment = null;
    this.statusError = '';
  }

  progressPayment(statut: string) {
    if (!this.progressingPayment || this.statusSaving) return;
    this.statusSaving = true;
    this.statusError = '';
    this.api.updatePaymentStatus(this.progressingPayment.id, statut).subscribe({
      next: updated => {
        this.payments = this.payments.map(payment => payment.id === updated.id ? updated : payment);
        this.statusSaving = false;
        this.progressingPayment = null;
        this.success = `Paiement ${updated.reference} mis à jour.`;
      },
      error: err => {
        this.statusSaving = false;
        this.statusError = err?.error?.message || 'Impossible de changer le statut du paiement.';
      }
    });
  }

  addPayment() {
    this.clearMessages();
    this.api.addPayment(this.paymentForm.getRawValue()).subscribe({
      next: payment => {
        this.payments = [payment, ...this.payments];
        this.success = 'Paiement ajoute.';
        this.paymentForm.markAsPristine();
        this.closeForm();
      },
      error: err => this.error = err?.error?.message || 'Impossible d ajouter le paiement.'
    });
  }

  closeForm() {
    if (this.paymentForm.dirty && !confirm('Abandonner les modifications ?')) return;
    this.formOpen = false;
    this.paymentForm.reset({ reference: '', type: 'ENCAISSEMENT', partnerType: 'CLIENT', partnerName: this.clients[0]?.nomSociete ?? '', orderType: 'SALE', orderId: null, montant: 0, statut: 'EN_ATTENTE', date:this.today() });
  }

  private clearMessages() {
    this.success = '';
    this.error = '';
  }

  syncPaymentType() {
    const encaissement = this.paymentForm.value.type === 'ENCAISSEMENT';
    this.paymentForm.patchValue({
      partnerType: encaissement ? 'CLIENT' : 'FOURNISSEUR',
      orderType: encaissement ? 'SALE' : 'PURCHASE',
      orderId: null,
      partnerName: encaissement ? (this.clients[0]?.nomSociete ?? '') : (this.suppliers[0]?.raisonSociale ?? '')
    });
  }

  partners() {
    return this.paymentForm.value.type === 'ENCAISSEMENT'
      ? this.clients.map(client => client.nomSociete)
      : this.suppliers.map(supplier => supplier.raisonSociale);
  }

  orders() {
    return this.paymentForm.value.type === 'ENCAISSEMENT' ? this.sales : this.purchases;
  }
  private today(){return new Date().toISOString().slice(0,10);}
}
