import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { NgFor, NgIf } from '@angular/common';
import { ApiService } from '../core/api.service';

@Component({
  standalone: true,
  imports: [FormsModule, NgFor, NgIf],
  template: `
    <div class="erp-section-head">
      <div>
        <span class="erp-kicker">Assistant metier</span>
        <h2 class="erp-title">Analyse IA pour stock, ventes et fournisseurs</h2>
        <p class="erp-subtitle">Posez une question operationnelle; l assistant utilise le contexte ERP disponible cote backend.</p>
      </div>
    </div>

    <section class="grid gap-4 xl:grid-cols-[1fr_340px]">
      <div class="erp-panel">
        <div class="mb-4 flex flex-col gap-2 md:flex-row md:items-center md:justify-between">
          <div>
            <h3 class="text-lg font-black text-slate-950">Question metier</h3>
            <p class="text-sm text-slate-500">Demandez une priorite, un risque ou une synthese exploitable.</p>
          </div>
        </div>
        <textarea class="erp-textarea min-h-32" [(ngModel)]="question"></textarea>
        <div class="mt-4 flex flex-wrap gap-2">
          <button class="erp-button-primary" (click)="ask()" [disabled]="loading || !question.trim()">{{ loading ? 'Analyse...' : 'Analyser' }}</button>
          <button class="erp-button" *ngFor="let prompt of prompts" (click)="question = prompt">{{ prompt }}</button>
        </div>
        <div class="erp-alert-danger mt-4" *ngIf="error">{{ error }}</div>
      </div>

      <aside class="erp-panel">
        <h3 class="text-lg font-black text-slate-950">Contextes disponibles</h3>
        <div class="mt-4 grid gap-3">
          <div class="rounded-md border border-slate-200 bg-slate-50 p-3" *ngFor="let card of contextCards">
            <strong class="block text-sm text-slate-950">{{ card.title }}</strong>
            <small class="text-slate-500">{{ card.text }}</small>
          </div>
        </div>
      </aside>
    </section>

    <section class="erp-panel mt-4">
      <h3 class="mb-4 text-lg font-black text-slate-950">Historique de session</h3>
      <div class="grid max-h-[32rem] gap-3 overflow-y-auto pr-2" *ngIf="history.length; else emptyHistory">
        <details class="rounded-md border border-slate-200 bg-slate-50 p-4" *ngFor="let item of history" open>
          <summary class="cursor-pointer text-sm font-black text-slate-950">{{ item.question }}</summary>
          <p class="mt-2 whitespace-pre-line text-sm leading-6 text-slate-700">{{ item.answer }}</p>
        </details>
      </div>
      <ng-template #emptyHistory>
        <p class="erp-empty">Aucune analyse encore lancee.</p>
      </ng-template>
    </section>
  `
})
export class AiComponent {
  question = 'Quels produits sont en rupture et quelles actions recommander ?';
  loading = false;
  error = '';
  history: { question: string; answer: string }[] = [];
  prompts = [
    'Quels produits sont en rupture ?',
    'Resume les risques de stock cette semaine.',
    'Quelles ventes peuvent etre bloquees par le stock ?',
    'Quels paiements dois-je relancer ?',
    'Propose un plan de reassort prioritaire.'
  ];
  contextCards = [
    { title: 'Stock', text: 'Produits, seuils minimums, mouvements et alertes.' },
    { title: 'Operations', text: 'Ventes, achats, paiements et fournisseurs.' },
    { title: 'Import/export', text: 'Dossiers de transport et statuts logistiques.' }
  ];

  constructor(private api: ApiService) {}

  ask() {
    const asked = this.question.trim();
    if (!asked) return;
    this.loading = true;
    this.error = '';
    this.api.ai(asked).subscribe({
      next: response => {
        this.history = [{ question: asked, answer: response.answer || 'Aucune reponse.' }, ...this.history];
        this.loading = false;
      },
      error: err => {
        this.error = err?.error?.message || 'Impossible de joindre l assistant IA.';
        this.loading = false;
      }
    });
  }
}
