import { Component, OnInit } from '@angular/core';
import { DecimalPipe, NgClass, NgFor, NgIf } from '@angular/common';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService, Client, Order, Payment, Supplier } from '../core/api.service';
import { displayLabel, paymentStatusOptions, paymentTypeOptions, statusTone } from '../core/display-labels';

@Component({
  standalone: true,
  imports: [DecimalPipe, NgClass, NgFor, NgIf, FormsModule, ReactiveFormsModule],
  template: `
    <div class="erp-section-head">
      <div>
        <span class="erp-kicker">Operations</span>
        <h2 class="erp-title">Finance</h2>
        <p class="erp-subtitle">Consultez les paiements et ajoutez une operation financiere au besoin.</p>
      </div>
      <button class="erp-button-primary" (click)="formOpen = true" *ngIf="!formOpen">Nouveau paiement</button>
    </div>

    <div class="mb-4 grid gap-3">
      <div class="erp-alert-success" *ngIf="success">{{ success }}</div>
      <div class="erp-alert-danger" *ngIf="error">{{ error }}</div>
    </div>

    <section class="grid gap-4">
      <div class="erp-panel fixed inset-x-4 top-8 z-50 max-h-[90vh] overflow-auto shadow-2xl md:inset-x-[15vw]" *ngIf="formOpen" role="dialog" aria-modal="true">
        <div class="mb-4 flex items-start justify-between gap-3">
          <div>
            <h3 class="text-lg font-black text-slate-950">Nouveau paiement</h3>
            <p class="mt-1 text-sm text-slate-500">Enregistrez un encaissement ou un decaissement.</p>
          </div>
          <button class="erp-button" (click)="closeForm()">Fermer</button>
        </div>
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
          <button class="erp-button-primary md:col-span-2 xl:col-span-4" [disabled]="paymentForm.invalid">Ajouter paiement</button>
        </form>
      </div>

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
            <thead><tr><th>Reference</th><th>Type</th><th>Partenaire</th><th>Commande</th><th>Montant</th><th>Statut</th></tr></thead>
            <tbody>
            <tr *ngFor="let p of displayedPayments">
                <td class="font-black text-slate-950">{{ p.reference }}</td>
                <td>{{ displayLabel(p.type) }}</td>
                <td>{{ p.partnerName || '-' }}</td>
                <td>{{ p.orderType || '-' }} {{ p.orderId || '' }}</td>
                <td>{{ p.montant | number:'1.0-0' }} MAD</td>
                <td><span class="erp-badge" [ngClass]="statusTone(p.statut)">{{ displayLabel(p.statut) }}</span></td>
              </tr>
            </tbody>
          </table>
        </div>
        <div class="mt-4 flex justify-end gap-2"><button class="erp-button" [disabled]="page===0" (click)="page=page-1">Precedent</button><span class="px-3 py-2">{{page+1}} / {{paymentPages}}</span><button class="erp-button" [disabled]="page+1>=paymentPages" (click)="page=page+1">Suivant</button></div>
        <p class="erp-empty mt-4" *ngIf="!payments.length">Aucun paiement enregistre.</p>
      </div>
    </section>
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
  search = '';
  page = 0;
  get filteredPayments() { const q=this.search.toLowerCase(); return this.payments.filter(p=>[p.reference,p.partnerName,p.statut,p.type].some(v=>String(v||'').toLowerCase().includes(q))); }
  get displayedPayments() { return this.filteredPayments.slice(this.page*20,this.page*20+20); }
  get paymentPages() { return Math.max(1,Math.ceil(this.filteredPayments.length/20)); }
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
    statut: ['EN_ATTENTE']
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

  addPayment() {
    this.clearMessages();
    this.api.addPayment(this.paymentForm.getRawValue()).subscribe({
      next: payment => {
        this.payments = [payment, ...this.payments];
        this.success = 'Paiement ajoute.';
        this.closeForm();
      },
      error: err => this.error = err?.error?.message || 'Impossible d ajouter le paiement.'
    });
  }

  closeForm() {
    this.formOpen = false;
    this.paymentForm.reset({ reference: '', type: 'ENCAISSEMENT', partnerType: 'CLIENT', partnerName: this.clients[0]?.nomSociete ?? '', orderType: 'SALE', orderId: null, montant: 0, statut: 'EN_ATTENTE' });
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
}
