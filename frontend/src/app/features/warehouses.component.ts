import { Component, OnInit } from '@angular/core';
import { DecimalPipe, NgFor, NgIf } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../core/api.service';

@Component({
  standalone: true,
  imports: [DecimalPipe, NgFor, NgIf, ReactiveFormsModule],
  template: `
    <div class="erp-section-head">
      <div>
        <span class="erp-kicker">Stock</span>
        <h2 class="erp-title">Depots</h2>
        <p class="erp-subtitle">Gerez les lieux de stockage dans une interface dediee.</p>
      </div>
      <button class="erp-button-primary" (click)="formOpen = true" *ngIf="!formOpen">Ajouter depot</button>
    </div>

    <div class="mb-4 grid gap-3">
      <div class="erp-alert-success" *ngIf="success">{{ success }}</div>
      <div class="erp-alert-danger" *ngIf="error">{{ error }}</div>
    </div>

    <section class="grid gap-4">
      <div class="erp-panel" *ngIf="formOpen">
        <div class="mb-4 flex items-start justify-between gap-3">
          <div>
            <h3 class="text-lg font-black text-slate-950">Nouveau depot</h3>
            <p class="mt-1 text-sm text-slate-500">Ajoutez un lieu de stockage avec sa capacite indicative.</p>
          </div>
          <button class="erp-button" (click)="closeForm()">Fermer</button>
        </div>
        <form class="grid gap-3 md:grid-cols-[1fr_1.5fr_180px_auto]" [formGroup]="warehouseForm" (ngSubmit)="addWarehouse()">
          <input class="erp-input mt-0" placeholder="Nom depot" formControlName="nom">
          <input class="erp-input mt-0" placeholder="Adresse" formControlName="adresse">
          <input class="erp-input mt-0" type="number" placeholder="Capacite" formControlName="capacite">
          <button class="erp-button-primary" [disabled]="warehouseForm.invalid || savingWarehouse">Enregistrer</button>
        </form>
      </div>

      <div class="erp-panel">
        <div class="mb-4 flex items-center justify-between gap-3">
          <div>
            <h3 class="text-lg font-black text-slate-950">Liste depots</h3>
            <p class="text-sm text-slate-500">{{ warehouses.length }} depot(s)</p>
          </div>
          <button class="erp-button" (click)="load()">Actualiser</button>
        </div>
        <div class="grid gap-3 md:grid-cols-2 xl:grid-cols-3">
          <div class="rounded-md border border-slate-200 bg-slate-50 p-3" *ngFor="let w of warehouses">
            <strong class="block text-slate-950">{{ w.nom }}</strong>
            <small class="block text-slate-500">{{ w.adresse || '-' }}</small>
            <span class="mt-2 inline-block text-xs font-bold text-slate-600">Capacite {{ w.capacite | number:'1.0-0' }}</span>
          </div>
        </div>
        <p class="erp-empty mt-4" *ngIf="!warehouses.length">Aucun depot enregistre.</p>
      </div>
    </section>
  `
})
export class WarehousesComponent implements OnInit {
  warehouses: any[] = [];
  formOpen = false;
  savingWarehouse = false;
  success = '';
  error = '';

  warehouseForm = this.fb.group({
    nom: ['', Validators.required],
    adresse: [''],
    capacite: [0]
  });

  constructor(private api: ApiService, private fb: FormBuilder) {}

  ngOnInit() {
    this.load();
  }

  load() {
    this.api.warehouses().subscribe({
      next: items => this.warehouses = items,
      error: () => this.error = 'Impossible de charger les depots.'
    });
  }

  addWarehouse() {
    this.savingWarehouse = true;
    this.clearMessages();
    this.api.addWarehouse(this.warehouseForm.getRawValue()).subscribe({
      next: warehouse => {
        this.warehouses = [...this.warehouses, warehouse].sort((a, b) => a.nom.localeCompare(b.nom));
        this.success = 'Depot ajoute.';
        this.savingWarehouse = false;
        this.closeForm();
      },
      error: err => {
        this.error = err?.error?.message || 'Impossible d ajouter le depot.';
        this.savingWarehouse = false;
      }
    });
  }

  closeForm() {
    this.formOpen = false;
    this.warehouseForm.reset({ nom: '', adresse: '', capacite: 0 });
  }

  private clearMessages() {
    this.success = '';
    this.error = '';
  }
}
