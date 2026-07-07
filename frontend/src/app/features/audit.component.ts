import { Component, OnInit } from '@angular/core';
import { DatePipe, NgFor, NgIf } from '@angular/common';
import { ApiService, AuditEvent } from '../core/api.service';

@Component({
  standalone: true,
  imports: [DatePipe, NgFor, NgIf],
  template: `
    <div class="erp-section-head">
      <div>
        <span class="erp-kicker">Administration</span>
        <h2 class="erp-title">Journal d audit</h2>
        <p class="erp-subtitle">Trace des connexions et actions importantes sur les donnees ERP.</p>
      </div>
      <button class="erp-button" (click)="load()">Actualiser</button>
    </div>

    <div class="erp-alert-danger mb-4" *ngIf="error">{{ error }}</div>

    <section class="erp-panel">
      <div class="erp-table-wrap">
        <table class="erp-table">
          <thead><tr><th>Date</th><th>Utilisateur</th><th>Action</th><th>Entite</th><th>Identifiant</th></tr></thead>
          <tbody>
            <tr *ngFor="let event of events">
              <td>{{ event.createdAt | date:'short' }}</td>
              <td class="font-semibold text-slate-950">{{ event.actor || 'system' }}</td>
              <td>{{ event.action }}</td>
              <td>{{ event.entityName || '-' }}</td>
              <td>{{ event.entityId || '-' }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <p class="erp-empty mt-4" *ngIf="!events.length && !error">Aucun evenement d audit.</p>
    </section>
  `
})
export class AuditComponent implements OnInit {
  events: AuditEvent[] = [];
  error = '';

  constructor(private api: ApiService) {}

  ngOnInit() {
    this.load();
  }

  load() {
    this.error = '';
    this.api.auditEvents().subscribe({
      next: events => this.events = events,
      error: err => this.error = err?.error?.message || 'Acces audit reserve a l administrateur.'
    });
  }
}
