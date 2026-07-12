import { Component, OnInit } from '@angular/core';
import { DecimalPipe, NgClass, NgFor, NgIf } from '@angular/common';
import { ApiService } from '../core/api.service';
import { displayLabel, statusTone } from '../core/display-labels';

@Component({
  standalone: true,
  imports: [DecimalPipe, NgClass, NgFor, NgIf],
  template: `
    <div class="erp-section-head">
      <div>
        <span class="erp-kicker">Pilotage temps reel</span>
        <h2 class="erp-title">Synthese stock, ventes, achats et finance</h2>
        <p class="erp-subtitle">Indicateurs consolidés avec alertes opérationnelles.</p>
      </div>
      <div class="flex flex-wrap gap-2">
        <button class="erp-button-primary" (click)="downloadReport('stock', 'csv')">Exporter stock</button>
        <button class="erp-button" (click)="downloadReport('stock', 'xlsx')">Excel stock</button>
        <button class="erp-button" (click)="downloadReport('stock', 'pdf')">PDF stock</button>
        <button class="erp-button" (click)="downloadReport('sales', 'csv')">Exporter ventes</button>
        <button class="erp-button" (click)="downloadReport('sales', 'pdf')">PDF ventes</button>
      </div>
    </div>

    <div class="erp-alert-danger mb-4" *ngIf="error">{{ error }}</div>
    <div class="grid gap-3 md:grid-cols-2 xl:grid-cols-4" *ngIf="data; else loadingState">
      <section class="erp-panel" *ngFor="let metric of metrics">
        <p class="text-xs font-bold uppercase text-slate-500">{{ metric.label }}</p>
        <strong class="mt-2 block text-2xl font-black text-slate-950">{{ metric.value }}</strong>
        <span class="mt-1 block text-xs font-semibold" [class.text-emerald-700]="metric.good" [class.text-amber-700]="!metric.good">{{ metric.hint }}</span>
      </section>
    </div>

    <div class="mt-4 grid gap-4 xl:grid-cols-[1.15fr_.85fr]">
      <section class="erp-panel">
        <div class="mb-4 flex items-center justify-between gap-3">
          <div>
            <h3 class="text-lg font-black text-slate-950">Comparaison ventes / achats</h3>
            <p class="text-sm text-slate-500">Vue mensuelle des ventes et achats.</p>
          </div>
        </div>
        <div class="grid gap-3">
          <div *ngFor="let row of chartRows">
            <div class="mb-1 flex justify-between text-xs font-bold uppercase text-slate-500">
              <span>{{ row.mois }}</span>
              <span>{{ row.vente | number:'1.0-0' }} / {{ row.achat | number:'1.0-0' }} MAD</span>
            </div>
            <div class="grid gap-1">
              <div class="h-3 rounded-full bg-slate-100"><div class="h-3 rounded-full bg-blue-700" [style.width.%]="barWidth(row.vente)"></div></div>
              <div class="h-3 rounded-full bg-slate-100"><div class="h-3 rounded-full bg-teal-600" [style.width.%]="barWidth(row.achat)"></div></div>
            </div>
          </div>
          <p class="erp-empty" *ngIf="!chartRows.length">Aucune donnee mensuelle disponible.</p>
        </div>
      </section>

      <section class="erp-panel">
        <h3 class="text-lg font-black text-slate-950">Activite recente</h3>
        <div class="mt-4 grid gap-3">
          <div class="rounded-md border border-slate-200 bg-slate-50 p-3" *ngFor="let item of data?.activiteRecente">
            <span class="erp-badge" [ngClass]="statusTone(item.action)">{{ displayLabel(item.action) }}</span>
            <p class="mt-2 text-sm font-semibold text-slate-800">{{ item.libelle }}</p>
            <small class="text-slate-500">{{ item.date }}</small>
          </div>
          <p class="erp-empty" *ngIf="!data?.activiteRecente?.length">Aucune activite recente.</p>
        </div>
      </section>
    </div>

    <section class="erp-panel mt-4">
      <div class="mb-4 flex flex-col gap-2 md:flex-row md:items-center md:justify-between">
        <div>
          <h3 class="text-lg font-black text-slate-950">Produits sous seuil</h3>
          <p class="text-sm text-slate-500">Prioriser les ruptures avant validation des ventes.</p>
        </div>
        <span class="erp-badge border-amber-200 bg-amber-50 text-amber-800">{{ data?.produitsSousSeuil || 0 }} alerte(s)</span>
      </div>
      <div class="erp-table-wrap">
        <table class="erp-table">
          <thead><tr><th>Reference</th><th>Designation</th><th>Categorie</th><th>Stock</th><th>Minimum</th></tr></thead>
          <tbody>
            <tr *ngFor="let item of data?.produitsRupture">
              <td class="font-bold text-slate-950">{{ item.reference }}</td>
              <td>{{ item.designation }}</td>
              <td>{{ item.categorie || '-' }}</td>
              <td>{{ item.stockActuel }}</td>
              <td>{{ item.stockMinimum }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <p class="erp-empty mt-4" *ngIf="!data?.produitsRupture?.length">Aucun produit sous seuil.</p>
    </section>

    <ng-template #loadingState>
      <section class="erp-empty">Chargement du tableau de bord...</section>
    </ng-template>
  `
})
export class DashboardComponent implements OnInit {
  data: any;
  error = '';
  displayLabel = displayLabel;
  statusTone = statusTone;

  constructor(private api: ApiService) {}

  ngOnInit() {
    this.api.dashboard().subscribe({
      next: data => this.data = data,
      error: () => this.error = 'Impossible de charger les indicateurs.'
    });
  }

  get metrics() {
    if (!this.data) return [];
    return [
      { label: 'Valeur stock', value: `${this.format(this.data.valeurStock)} MAD`, hint: `${this.data.totalProduits || 0} produits suivis`, good: true },
      { label: 'Chiffre affaires', value: `${this.format(this.data.chiffreAffaires)} MAD`, hint: 'Ventes cumulées', good: true },
      { label: 'Achats', value: `${this.format(this.data.achatsMensuels)} MAD`, hint: 'Commandes fournisseurs', good: true },
      { label: 'Paiements attente', value: `${this.data.paiementsEnAttente || 0}`, hint: `${this.format(this.data.montantPaiementsEnAttente)} MAD`, good: false }
    ];
  }

  get chartRows() {
    const ventes = this.data?.ventesParMois || [];
    const achats = this.data?.achatsParMois || [];
    const months = [...new Set([...ventes.map((v: any) => v.mois), ...achats.map((a: any) => a.mois)])];
    return months.map(mois => ({
      mois,
      vente: Number(ventes.find((v: any) => v.mois === mois)?.total || 0),
      achat: Number(achats.find((a: any) => a.mois === mois)?.total || 0)
    }));
  }

  barWidth(value: number) {
    const max = Math.max(1, ...this.chartRows.flatMap(row => [row.vente, row.achat]));
    return Math.max(5, Math.round((value / max) * 100));
  }

  private format(value: any) {
    return new Intl.NumberFormat('fr-MA', { maximumFractionDigits: 0 }).format(Number(value || 0));
  }

  downloadReport(type: 'stock' | 'sales', format: 'csv' | 'xlsx' | 'pdf') {
    this.api.downloadReport(type, format).subscribe({
      next: blob => this.saveBlob(blob, `rapport-${type}.${format}`),
      error: () => this.error = 'Impossible de telecharger le rapport.'
    });
  }

  private saveBlob(blob: Blob, filename: string) {
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = filename;
    link.click();
    URL.revokeObjectURL(url);
  }
}
