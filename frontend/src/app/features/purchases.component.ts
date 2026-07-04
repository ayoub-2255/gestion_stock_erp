import { Component, OnInit } from '@angular/core';
import { DecimalPipe, NgClass, NgFor, NgIf } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { displayLabel, purchaseStatusOptions, statusTone } from '../core/display-labels';

@Component({
  standalone: true,
  imports: [DecimalPipe, NgClass, NgFor, NgIf, ReactiveFormsModule],
  template: `
    <div class="erp-section-head">
      <div>
        <span class="erp-kicker">Operations</span>
        <h2 class="erp-title">Achats</h2>
        <p class="erp-subtitle">Gerez les commandes fournisseurs sans melanger les autres operations.</p>
      </div>
      <button class="erp-button-primary" (click)="formOpen = true" *ngIf="!formOpen">Nouvel achat</button>
    </div>

    <div class="mb-4 grid gap-3">
      <div class="erp-alert-success" *ngIf="success">{{ success }}</div>
      <div class="erp-alert-danger" *ngIf="error">{{ error }}</div>
    </div>

    <section class="grid gap-4">
      <div class="erp-panel" *ngIf="formOpen">
        <div class="mb-4 flex items-start justify-between gap-3">
          <div>
            <h3 class="text-lg font-black text-slate-950">Nouvel achat</h3>
            <p class="mt-1 text-sm text-slate-500">Le fournisseur est choisi depuis la page Fournisseurs.</p>
          </div>
          <button class="erp-button" (click)="closeForm()">Fermer</button>
        </div>
        <div class="erp-empty mb-4" *ngIf="!suppliers.length">
          Aucun fournisseur enregistre. Creez un fournisseur dans Catalogue > Fournisseurs.
        </div>
        <form class="grid gap-3 md:grid-cols-2 xl:grid-cols-5" [formGroup]="purchaseForm" (ngSubmit)="addPurchase()">
          <input class="erp-input mt-0" placeholder="Numero" formControlName="numero">
          <select class="erp-select mt-0" formControlName="fournisseur" [disabled]="!suppliers.length">
            <option value="">Choisir un fournisseur</option>
            <option *ngFor="let s of suppliers" [value]="s.raisonSociale">{{ s.raisonSociale }}</option>
          </select>
          <select class="erp-select mt-0" formControlName="statut">
            <option *ngFor="let option of purchaseStatusOptions" [value]="option.value">{{ option.label }}</option>
          </select>
          <input class="erp-input mt-0" type="number" placeholder="Total MAD" formControlName="total">
          <input class="erp-input mt-0" type="date" formControlName="date">
          <button class="erp-button-primary md:col-span-2 xl:col-span-5" [disabled]="purchaseForm.invalid || !suppliers.length">Ajouter achat</button>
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
            <thead><tr><th>Numero</th><th>Fournisseur</th><th>Statut</th><th>Total</th><th>Date</th></tr></thead>
            <tbody>
              <tr *ngFor="let row of purchases">
                <td class="font-black text-slate-950">{{ row.numero }}</td>
                <td>{{ row.fournisseur }}</td>
                <td><span class="erp-badge" [ngClass]="statusTone(row.statut)">{{ displayLabel(row.statut) }}</span></td>
                <td>{{ row.total | number:'1.0-0' }} MAD</td>
                <td>{{ row.date }}</td>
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
  purchases: any[] = [];
  suppliers: any[] = [];
  formOpen = false;
  success = '';
  error = '';

  purchaseForm = this.fb.group({ numero: [''], fournisseur: ['', Validators.required], statut: ['COMMANDEE'], total: [0, Validators.required], date: [this.today()] });

  constructor(private api: ApiService, private fb: FormBuilder) {}

  ngOnInit() {
    this.load();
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
    });
  }

  addPurchase() {
    this.clearMessages();
    this.api.addPurchase(this.purchaseForm.getRawValue()).subscribe({
      next: purchase => {
        this.purchases = [purchase, ...this.purchases];
        this.success = 'Achat ajoute.';
        this.closeForm();
      },
      error: err => this.error = err?.error?.message || 'Impossible d ajouter l achat.'
    });
  }

  closeForm() {
    this.formOpen = false;
    this.purchaseForm.reset({ numero: '', fournisseur: this.suppliers[0]?.raisonSociale ?? '', statut: 'COMMANDEE', total: 0, date: this.today() });
  }

  private today() {
    return new Date().toISOString().slice(0, 10);
  }

  private clearMessages() {
    this.success = '';
    this.error = '';
  }
}
