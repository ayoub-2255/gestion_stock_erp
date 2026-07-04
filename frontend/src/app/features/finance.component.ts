import { Component, OnInit } from '@angular/core';
import { DecimalPipe, NgClass, NgFor, NgIf } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { displayLabel, paymentStatusOptions, paymentTypeOptions, statusTone } from '../core/display-labels';

@Component({
  standalone: true,
  imports: [DecimalPipe, NgClass, NgFor, NgIf, ReactiveFormsModule],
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
      <div class="erp-panel" *ngIf="formOpen">
        <div class="mb-4 flex items-start justify-between gap-3">
          <div>
            <h3 class="text-lg font-black text-slate-950">Nouveau paiement</h3>
            <p class="mt-1 text-sm text-slate-500">Enregistrez un encaissement ou un decaissement.</p>
          </div>
          <button class="erp-button" (click)="closeForm()">Fermer</button>
        </div>
        <form class="grid gap-3 md:grid-cols-2 xl:grid-cols-4" [formGroup]="paymentForm" (ngSubmit)="addPayment()">
          <input class="erp-input mt-0" placeholder="Reference" formControlName="reference">
          <select class="erp-select mt-0" formControlName="type">
            <option *ngFor="let option of paymentTypeOptions" [value]="option.value">{{ option.label }}</option>
          </select>
          <input class="erp-input mt-0" type="number" placeholder="Montant MAD" formControlName="montant">
          <select class="erp-select mt-0" formControlName="statut">
            <option *ngFor="let option of paymentStatusOptions" [value]="option.value">{{ option.label }}</option>
          </select>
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
        <div class="erp-table-wrap">
          <table class="erp-table">
            <thead><tr><th>Reference</th><th>Type</th><th>Montant</th><th>Statut</th></tr></thead>
            <tbody>
              <tr *ngFor="let p of payments">
                <td class="font-black text-slate-950">{{ p.reference }}</td>
                <td>{{ displayLabel(p.type) }}</td>
                <td>{{ p.montant | number:'1.0-0' }} MAD</td>
                <td><span class="erp-badge" [ngClass]="statusTone(p.statut)">{{ displayLabel(p.statut) }}</span></td>
              </tr>
            </tbody>
          </table>
        </div>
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
  payments: any[] = [];
  formOpen = false;
  success = '';
  error = '';

  paymentForm = this.fb.group({ reference: [''], type: ['ENCAISSEMENT'], montant: [0, Validators.required], statut: ['EN_ATTENTE'] });

  constructor(private api: ApiService, private fb: FormBuilder) {}

  ngOnInit() {
    this.load();
  }

  load() {
    this.api.payments().subscribe({
      next: items => this.payments = items,
      error: () => this.error = 'Impossible de charger les paiements.'
    });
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
    this.paymentForm.reset({ reference: '', type: 'ENCAISSEMENT', montant: 0, statut: 'EN_ATTENTE' });
  }

  private clearMessages() {
    this.success = '';
    this.error = '';
  }
}
