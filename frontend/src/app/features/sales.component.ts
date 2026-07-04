import { Component, OnInit } from '@angular/core';
import { DecimalPipe, NgClass, NgFor, NgIf } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { displayLabel, saleStatusOptions, statusTone } from '../core/display-labels';

@Component({
  standalone: true,
  imports: [DecimalPipe, NgClass, NgFor, NgIf, ReactiveFormsModule],
  template: `
    <div class="erp-section-head">
      <div>
        <span class="erp-kicker">Operations</span>
        <h2 class="erp-title">Ventes</h2>
        <p class="erp-subtitle">Suivez les ventes et ajoutez une commande quand c est necessaire.</p>
      </div>
      <button class="erp-button-primary" (click)="formOpen = true" *ngIf="!formOpen">Nouvelle vente</button>
    </div>

    <div class="mb-4 grid gap-3">
      <div class="erp-alert-success" *ngIf="success">{{ success }}</div>
      <div class="erp-alert-danger" *ngIf="error">{{ error }}</div>
    </div>

    <section class="grid gap-4">
      <div class="erp-panel" *ngIf="formOpen">
        <div class="mb-4 flex items-start justify-between gap-3">
          <div>
            <h3 class="text-lg font-black text-slate-950">Nouvelle vente</h3>
            <p class="mt-1 text-sm text-slate-500">Ajoutez une vente avec son statut et son total.</p>
          </div>
          <button class="erp-button" (click)="closeForm()">Fermer</button>
        </div>
        <form class="grid gap-3 md:grid-cols-2 xl:grid-cols-5" [formGroup]="saleForm" (ngSubmit)="addSale()">
          <input class="erp-input mt-0" placeholder="Numero" formControlName="numero">
          <input class="erp-input mt-0" placeholder="Client" formControlName="client">
          <select class="erp-select mt-0" formControlName="statut">
            <option *ngFor="let option of saleStatusOptions" [value]="option.value">{{ option.label }}</option>
          </select>
          <input class="erp-input mt-0" type="number" placeholder="Total MAD" formControlName="total">
          <input class="erp-input mt-0" type="date" formControlName="date">
          <button class="erp-button-primary md:col-span-2 xl:col-span-5" [disabled]="saleForm.invalid">Ajouter vente</button>
        </form>
      </div>

      <div class="erp-panel">
        <div class="mb-4 flex items-center justify-between gap-3">
          <div>
            <h3 class="text-lg font-black text-slate-950">Commandes ventes</h3>
            <p class="text-sm text-slate-500">{{ sales.length }} vente(s)</p>
          </div>
          <button class="erp-button" (click)="load()">Actualiser</button>
        </div>
        <div class="erp-table-wrap">
          <table class="erp-table">
            <thead><tr><th>Numero</th><th>Client</th><th>Statut</th><th>Total</th><th>Date</th></tr></thead>
            <tbody>
              <tr *ngFor="let row of sales">
                <td class="font-black text-slate-950">{{ row.numero }}</td>
                <td>{{ row.client }}</td>
                <td><span class="erp-badge" [ngClass]="statusTone(row.statut)">{{ displayLabel(row.statut) }}</span></td>
                <td>{{ row.total | number:'1.0-0' }} MAD</td>
                <td>{{ row.date }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <p class="erp-empty mt-4" *ngIf="!sales.length">Aucune vente enregistree.</p>
      </div>
    </section>
  `
})
export class SalesComponent implements OnInit {
  saleStatusOptions = saleStatusOptions;
  displayLabel = displayLabel;
  statusTone = statusTone;
  sales: any[] = [];
  formOpen = false;
  success = '';
  error = '';

  saleForm = this.fb.group({ numero: [''], client: ['', Validators.required], statut: ['EN_PREPARATION'], total: [0, Validators.required], date: [this.today()] });

  constructor(private api: ApiService, private fb: FormBuilder) {}

  ngOnInit() {
    this.load();
  }

  load() {
    this.api.sales().subscribe({
      next: items => this.sales = items,
      error: () => this.error = 'Impossible de charger les ventes.'
    });
  }

  addSale() {
    this.clearMessages();
    this.api.addSale(this.saleForm.getRawValue()).subscribe({
      next: sale => {
        this.sales = [sale, ...this.sales];
        this.success = 'Vente ajoutee.';
        this.closeForm();
      },
      error: err => this.error = err?.error?.message || 'Impossible d ajouter la vente.'
    });
  }

  closeForm() {
    this.formOpen = false;
    this.saleForm.reset({ numero: '', client: '', statut: 'EN_PREPARATION', total: 0, date: this.today() });
  }

  private today() {
    return new Date().toISOString().slice(0, 10);
  }

  private clearMessages() {
    this.success = '';
    this.error = '';
  }
}
