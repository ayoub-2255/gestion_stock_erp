import { NgClass, NgFor, NgIf } from '@angular/common';
import { Component, EventEmitter, Input, Output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DisplayOption, displayLabel, statusTone } from '../core/display-labels';
import { ErpModalComponent } from './erp-modal.component';

@Component({
  selector: 'app-operation-status-dialog',
  standalone: true,
  imports: [FormsModule, NgClass, NgFor, NgIf, ErpModalComponent],
  template: `
    <app-erp-modal
      [title]="'Faire progresser ' + entityLabel"
      kicker="Suivi d'opération"
      subtitle="Choisissez la prochaine étape autorisée."
      size="sm"
      (closeRequested)="close()">
      <div class="grid gap-4">
        <div class="grid gap-2 rounded-md border border-slate-200 bg-slate-50 p-4 sm:grid-cols-2">
          <div><span class="erp-label">Statut actuel</span><span class="erp-badge" [ngClass]="statusTone(currentStatus)">{{ displayLabel(currentStatus) }}</span></div>
          <label><span class="erp-label">Prochaine étape</span>
            <select class="erp-select" [(ngModel)]="selectedStatus" (ngModelChange)="dirty=true" [disabled]="saving">
              <option *ngFor="let option of options" [value]="option.value">{{ option.label }}</option>
            </select>
          </label>
        </div>
        <div class="erp-alert-danger" *ngIf="error">{{ error }}</div>
        <div class="rounded-md border border-amber-200 bg-amber-50 p-3 text-sm font-semibold text-amber-900" *ngIf="warning">{{ warning }}</div>
        <div class="flex justify-end gap-2">
          <button type="button" class="erp-button" (click)="close()" [disabled]="saving">Annuler</button>
          <button type="button" class="erp-button-primary" (click)="submit()" [disabled]="saving || !selectedStatus">
            {{ saving ? 'Mise à jour...' : 'Confirmer' }}
          </button>
        </div>
      </div>
    </app-erp-modal>
  `
})
export class OperationStatusDialogComponent {
  @Input() entityLabel = "l'opération";
  @Input({ required: true }) currentStatus = '';
  @Input() options: DisplayOption[] = [];
  @Input() warning = '';
  @Input() error = '';
  @Input() saving = false;
  @Output() closed = new EventEmitter<void>();
  @Output() submitted = new EventEmitter<string>();

  displayLabel = displayLabel;
  statusTone = statusTone;
  dirty = false;
  private initializedFor = '';
  selectedStatus = '';

  ngDoCheck() {
    const key = `${this.currentStatus}:${this.options.map(option => option.value).join(',')}`;
    if (key !== this.initializedFor) {
      this.initializedFor = key;
      this.selectedStatus = this.options[0]?.value ?? '';
      this.dirty = false;
    }
  }

  close() {
    if (this.saving) return;
    if (this.dirty && !confirm('Abandonner le changement de statut ?')) return;
    this.closed.emit();
  }

  submit() {
    if (this.saving || !this.selectedStatus) return;
    this.submitted.emit(this.selectedStatus);
  }
}
