import { CommonModule } from '@angular/common';
import { Component, OnInit } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { debounceTime } from 'rxjs';
import { ApiService, Shipment } from '../core/api.service';
import { displayLabel, nextStatusOptions, shipmentModeOptions, shipmentStatusOptions, statusTone } from '../core/display-labels';
import { ErpModalComponent } from '../shared/erp-modal.component';
import { ErpPaginationComponent } from '../shared/erp-pagination.component';
import { OperationStatusDialogComponent } from '../shared/operation-status-dialog.component';

@Component({
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, ErpModalComponent, ErpPaginationComponent, OperationStatusDialogComponent],
  template: `
    <div class="erp-section-head">
      <div><span class="erp-kicker">Logistique</span><h2 class="erp-title">Import / Export</h2><p class="erp-subtitle">Suivez les dossiers, modes, ports, statuts et dates prévues.</p></div>
      <button class="erp-button-primary" (click)="open()">Nouveau dossier</button>
    </div>
    <div class="mb-4 grid gap-3"><div class="erp-alert-success" *ngIf="success">{{success}}</div><div class="erp-alert-danger" *ngIf="error">{{error}}</div></div>
    <section class="erp-panel">
      <div class="mb-4 flex justify-between gap-3"><input class="erp-input mt-0 max-w-md" [formControl]="search" placeholder="Rechercher référence, mode, port ou statut..."><button class="erp-button" (click)="load()">Actualiser</button></div>
      <div class="erp-table-wrap"><table class="erp-table">
        <thead><tr><th>Référence</th><th>Mode</th><th>Port</th><th>Statut</th><th>ETA</th><th>Action</th></tr></thead>
        <tbody><tr *ngFor="let shipment of shipments">
          <td class="font-black">{{shipment.reference}}</td><td>{{displayLabel(shipment.mode)}}</td><td>{{shipment.port||'-'}}</td>
          <td><span class="erp-badge" [ngClass]="statusTone(shipment.statut)">{{displayLabel(shipment.statut)}}</span></td><td>{{shipment.eta||'-'}}</td>
          <td><button class="erp-button-primary" *ngIf="nextStatuses(shipment).length" (click)="openProgress(shipment)">Faire progresser</button></td>
        </tr></tbody>
      </table></div>
      <p class="erp-empty mt-4" *ngIf="!shipments.length">Aucun dossier.</p>
      <app-erp-pagination [page]="page" [pageSize]="pageSize" [totalPages]="totalPages" [totalElements]="totalElements" label="dossier(s)" (pageChange)="page=$event;load()" (pageSizeChange)="pageSize=$event;page=0;load()"></app-erp-pagination>
    </section>
    <app-erp-modal *ngIf="formOpen" title="Nouveau dossier" kicker="Import / Export" size="lg" (closeRequested)="close()">
      <div class="erp-alert-danger mb-4" *ngIf="modalError">{{modalError}}</div>
      <form class="grid gap-3 md:grid-cols-2" [formGroup]="form" (ngSubmit)="save()">
        <label><span class="erp-label">Référence</span><input class="erp-input" placeholder="Auto si vide" formControlName="reference"></label>
        <label><span class="erp-label">Mode</span><select class="erp-select" formControlName="mode"><option *ngFor="let option of modes" [value]="option.value">{{option.label}}</option></select></label>
        <label><span class="erp-label">Port / destination</span><select class="erp-select" formControlName="port"><option value="">Choisir</option><option *ngFor="let port of ports" [value]="port">{{port}}</option></select></label>
        <label><span class="erp-label">Statut</span><select class="erp-select" formControlName="statut"><option *ngFor="let option of statuses" [value]="option.value">{{option.label}}</option></select></label>
        <label><span class="erp-label">ETA</span><input class="erp-input" type="date" formControlName="eta"></label>
        <div class="flex justify-end gap-2 md:col-span-2"><button type="button" class="erp-button" (click)="close()">Annuler</button><button class="erp-button-primary" [disabled]="saving">{{saving?'Enregistrement...':'Ajouter'}}</button></div>
      </form>
    </app-erp-modal>
    <app-operation-status-dialog *ngIf="progressingShipment" entityLabel="le dossier" [currentStatus]="progressingShipment.statut" [options]="nextStatuses(progressingShipment)" [saving]="statusSaving" [error]="statusError" (closed)="closeProgress()" (submitted)="progressShipment($event)"></app-operation-status-dialog>
  `
})
export class ShipmentsComponent implements OnInit {
  modes = shipmentModeOptions;
  statuses = shipmentStatusOptions;
  ports = ['Tanger Med', 'Casablanca', 'Agadir', 'Nador', 'Algeciras'];
  displayLabel = displayLabel;
  statusTone = statusTone;
  shipments: Shipment[] = [];
  search = this.fb.control('');
  page = 0;
  pageSize = 20;
  totalPages = 1;
  totalElements = 0;
  formOpen = false;
  saving = false;
  success = '';
  error = '';
  modalError = '';
  progressingShipment: Shipment | null = null;
  statusSaving = false;
  statusError = '';
  form = this.fb.group({reference: [''], mode: ['MARITIME'], port: [''], statut: ['EN_PREPARATION'], eta: [this.today()]});

  constructor(private api: ApiService, private fb: FormBuilder) {}

  ngOnInit() {
    this.search.valueChanges.pipe(debounceTime(250)).subscribe(() => { this.page = 0; this.load(); });
    this.load();
  }

  load() {
    this.api.pagedList<Shipment>('shipments', {page: this.page, size: this.pageSize, search: this.search.value || '', sort: 'date'}).subscribe({
      next: response => {
        this.shipments = response.content;
        this.totalElements = response.totalElements;
        this.totalPages = Math.max(1, response.totalPages);
      },
      error: err => this.error = err?.error?.message || 'Chargement impossible.'
    });
  }

  nextStatuses(shipment: Shipment) { return nextStatusOptions('shipments', shipment.statut); }

  openProgress(shipment: Shipment) {
    this.progressingShipment = shipment;
    this.statusError = '';
  }

  closeProgress() {
    if (this.statusSaving) return;
    this.progressingShipment = null;
    this.statusError = '';
  }

  progressShipment(statut: string) {
    if (!this.progressingShipment || this.statusSaving) return;
    this.statusSaving = true;
    this.statusError = '';
    this.api.updateShipmentStatus(this.progressingShipment.id, statut).subscribe({
      next: updated => {
        this.shipments = this.shipments.map(shipment => shipment.id === updated.id ? updated : shipment);
        this.statusSaving = false;
        this.progressingShipment = null;
        this.success = `Dossier ${updated.reference} mis à jour.`;
      },
      error: err => {
        this.statusSaving = false;
        this.statusError = err?.error?.message || 'Impossible de changer le statut du dossier.';
      }
    });
  }

  open() {
    this.form.reset({reference: '', mode: 'MARITIME', port: '', statut: 'EN_PREPARATION', eta: this.today()});
    this.form.markAsPristine();
    this.modalError = '';
    this.formOpen = true;
  }

  close() {
    if (this.form.dirty && !confirm('Abandonner les modifications ?')) return;
    this.formOpen = false;
  }

  save() {
    if (this.saving) return;
    this.saving = true;
    this.api.addShipment(this.form.getRawValue()).subscribe({
      next: () => {
        this.saving = false;
        this.form.markAsPristine();
        this.formOpen = false;
        this.success = 'Dossier ajouté.';
        this.page = 0;
        this.load();
      },
      error: err => {
        this.saving = false;
        this.modalError = err?.error?.message || 'Enregistrement impossible.';
      }
    });
  }

  private today() { return new Date().toISOString().slice(0, 10); }
}
