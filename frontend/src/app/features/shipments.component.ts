import { Component, OnInit } from '@angular/core';
import { NgClass, NgFor, NgIf } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { displayLabel, shipmentModeOptions, shipmentStatusOptions, statusTone } from '../core/display-labels';

@Component({
  standalone: true,
  imports: [NgClass, NgFor, NgIf, ReactiveFormsModule],
  template: `
    <div class="erp-section-head">
      <div>
        <span class="erp-kicker">Operations</span>
        <h2 class="erp-title">Import / Export</h2>
        <p class="erp-subtitle">Suivez les dossiers logistiques dans une page dediee.</p>
      </div>
      <button class="erp-button-primary" (click)="formOpen = true" *ngIf="!formOpen">Nouveau dossier</button>
    </div>

    <div class="mb-4 grid gap-3">
      <div class="erp-alert-success" *ngIf="success">{{ success }}</div>
      <div class="erp-alert-danger" *ngIf="error">{{ error }}</div>
    </div>

    <section class="grid gap-4">
      <div class="erp-panel" *ngIf="formOpen">
        <div class="mb-4 flex items-start justify-between gap-3">
          <div>
            <h3 class="text-lg font-black text-slate-950">Nouveau dossier</h3>
            <p class="mt-1 text-sm text-slate-500">Creez un dossier import ou export avec son statut.</p>
          </div>
          <button class="erp-button" (click)="closeForm()">Fermer</button>
        </div>
        <form class="grid gap-3 md:grid-cols-2 xl:grid-cols-5" [formGroup]="shipmentForm" (ngSubmit)="addShipment()">
          <label><span class="erp-label">Reference</span><input class="erp-input" placeholder="Auto si vide" formControlName="reference"></label>
          <label><span class="erp-label">Mode</span>
            <select class="erp-select" formControlName="mode">
              <option *ngFor="let option of shipmentModeOptions" [value]="option.value">{{ option.label }}</option>
            </select>
          </label>
          <label><span class="erp-label">Port / destination</span>
            <select class="erp-select" formControlName="port">
              <option value="">Choisir un port</option>
              <option *ngFor="let port of ports" [value]="port">{{ port }}</option>
            </select>
          </label>
          <label><span class="erp-label">Statut</span>
            <select class="erp-select" formControlName="statut">
              <option *ngFor="let option of shipmentStatusOptions" [value]="option.value">{{ option.label }}</option>
            </select>
          </label>
          <label><span class="erp-label">ETA</span><input class="erp-input" type="date" formControlName="eta"></label>
          <button class="erp-button-primary md:col-span-2 xl:col-span-5" [disabled]="shipmentForm.invalid">Ajouter dossier</button>
        </form>
      </div>

      <div class="erp-panel">
        <div class="mb-4 flex items-center justify-between gap-3">
          <div>
            <h3 class="text-lg font-black text-slate-950">Dossiers import / export</h3>
            <p class="text-sm text-slate-500">{{ shipments.length }} dossier(s)</p>
          </div>
          <button class="erp-button" (click)="load()">Actualiser</button>
        </div>
        <div class="erp-table-wrap">
          <table class="erp-table">
            <thead><tr><th>Reference</th><th>Mode</th><th>Port</th><th>Statut</th><th>ETA</th></tr></thead>
            <tbody>
              <tr *ngFor="let s of shipments">
                <td class="font-black text-slate-950">{{ s.reference }}</td>
                <td>{{ displayLabel(s.mode) }}</td>
                <td>{{ s.port || '-' }}</td>
                <td><span class="erp-badge" [ngClass]="statusTone(s.statut)">{{ displayLabel(s.statut) }}</span></td>
                <td>{{ s.eta || '-' }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <p class="erp-empty mt-4" *ngIf="!shipments.length">Aucun dossier logistique enregistre.</p>
      </div>
    </section>
  `
})
export class ShipmentsComponent implements OnInit {
  shipmentModeOptions = shipmentModeOptions;
  shipmentStatusOptions = shipmentStatusOptions;
  ports = ['Tanger Med', 'Casablanca', 'Agadir', 'Nador', 'Algeciras'];
  displayLabel = displayLabel;
  statusTone = statusTone;
  shipments: any[] = [];
  formOpen = false;
  success = '';
  error = '';

  shipmentForm = this.fb.group({ reference: [''], mode: ['MARITIME'], port: [''], statut: ['EN_PREPARATION'], eta: [this.today()] });

  constructor(private api: ApiService, private fb: FormBuilder) {}

  ngOnInit() {
    this.load();
  }

  load() {
    this.api.shipments().subscribe({
      next: items => this.shipments = items,
      error: () => this.error = 'Impossible de charger les dossiers.'
    });
  }

  addShipment() {
    this.clearMessages();
    this.api.addShipment(this.shipmentForm.getRawValue()).subscribe({
      next: shipment => {
        this.shipments = [shipment, ...this.shipments];
        this.success = 'Dossier import / export ajoute.';
        this.closeForm();
      },
      error: err => this.error = err?.error?.message || 'Impossible d ajouter le dossier.'
    });
  }

  closeForm() {
    this.formOpen = false;
    this.shipmentForm.reset({ reference: '', mode: 'MARITIME', port: '', statut: 'EN_PREPARATION', eta: this.today() });
  }

  private today() {
    return new Date().toISOString().slice(0, 10);
  }

  private clearMessages() {
    this.success = '';
    this.error = '';
  }
}
