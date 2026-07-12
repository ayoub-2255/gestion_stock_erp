import { Component, OnInit } from '@angular/core';
import { NgFor, NgIf } from '@angular/common';
import { ApiService } from '../core/api.service';

@Component({
  standalone: true,
  imports: [NgFor, NgIf],
  template: `
    <div class="erp-section-head">
      <div>
        <span class="erp-kicker">Stock</span>
        <h2 class="erp-title">Vue stock</h2>
        <p class="erp-subtitle">Surveillez les niveaux et les alertes sans melanger la saisie operationnelle.</p>
      </div>
      <div class="flex flex-wrap gap-2">
        <button class="erp-button" (click)="downloadReport('csv')">CSV</button>
        <button class="erp-button" (click)="downloadReport('xlsx')">Excel</button>
        <button class="erp-button" (click)="downloadReport('pdf')">PDF</button>
        <button class="erp-button" (click)="load()">Actualiser</button>
      </div>
    </div>

    <section class="mb-4 grid gap-3 md:grid-cols-4">
      <div class="erp-panel">
        <p class="erp-label">Produits</p>
        <strong class="mt-2 block text-2xl font-black text-slate-950">{{ products.length }}</strong>
      </div>
      <div class="erp-panel">
        <p class="erp-label">Alertes</p>
        <strong class="mt-2 block text-2xl font-black text-red-700">{{ alerts.length }}</strong>
      </div>
      <div class="erp-panel">
        <p class="erp-label">Depots</p>
        <strong class="mt-2 block text-2xl font-black text-slate-950">{{ warehouses.length }}</strong>
      </div>
      <div class="erp-panel">
        <p class="erp-label">Mouvements</p>
        <strong class="mt-2 block text-2xl font-black text-slate-950">{{ movements.length }}</strong>
      </div>
    </section>

    <section class="grid gap-4">
      <div class="erp-panel">
        <div class="mb-4 flex items-start justify-between gap-3">
          <div>
            <h3 class="text-lg font-black text-slate-950">Alertes rupture</h3>
            <p class="text-sm text-slate-500">Produits sous seuil a traiter avant validation des ventes.</p>
          </div>
          <span class="erp-badge border-red-200 bg-red-50 text-red-700">{{ alerts.length }}</span>
        </div>
        <div class="grid gap-2 md:grid-cols-2">
          <div class="rounded-md border border-red-100 bg-red-50 p-3" *ngFor="let a of criticalAlerts">
            <div class="flex items-center justify-between gap-3">
              <strong class="text-sm text-red-950">{{ a.reference }}</strong>
              <span class="erp-badge border-red-200 bg-white text-red-700">{{ severity(a) }}</span>
            </div>
            <p class="mt-1 text-sm text-red-900">{{ a.designation }}</p>
            <small class="font-semibold text-red-700">{{ a.stockActuel }} / {{ a.stockMinimum }} disponible</small>
          </div>
          <p class="erp-empty md:col-span-2" *ngIf="!alerts.length">Aucune alerte active.</p>
          <p class="md:col-span-2 text-sm font-semibold text-slate-500" *ngIf="alerts.length>10">Affichage des 10 alertes les plus critiques sur {{alerts.length}}.</p>
        </div>
      </div>

      <div class="erp-panel">
        <h3 class="mb-4 text-lg font-black text-slate-950">Produits sous surveillance</h3>
        <div class="erp-table-wrap">
          <table class="erp-table">
            <thead><tr><th>Reference</th><th>Designation</th><th>Categorie</th><th>Stock</th><th>Statut</th></tr></thead>
            <tbody>
              <tr *ngFor="let p of products">
                <td class="font-black text-slate-950">{{ p.reference }}</td>
                <td>{{ p.designation }}</td>
                <td>{{ p.categorie || '-' }}</td>
                <td>{{ p.stockActuel }} / {{ p.stockMinimum }}</td>
                <td>
                  <span class="erp-badge" [class.border-red-200]="isLow(p)" [class.bg-red-50]="isLow(p)" [class.text-red-700]="isLow(p)" [class.border-emerald-200]="!isLow(p)" [class.bg-emerald-50]="!isLow(p)" [class.text-emerald-700]="!isLow(p)">
                    {{ isLow(p) ? 'Sous seuil' : 'OK' }}
                  </span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>
  `
})
export class StockComponent implements OnInit {
  movements: any[] = [];
  alerts: any[] = [];
  get criticalAlerts() { return [...this.alerts].sort((a,b)=>(a.stockActuel-a.stockMinimum)-(b.stockActuel-b.stockMinimum)).slice(0,10); }
  warehouses: any[] = [];
  products: any[] = [];
  error = '';

  constructor(private api: ApiService) {}

  ngOnInit() {
    this.load();
  }

  load() {
    this.api.movements().subscribe(items => this.movements = items);
    this.api.alerts().subscribe(items => this.alerts = items);
    this.api.warehouses().subscribe(items => this.warehouses = items);
    this.api.products().subscribe(items => this.products = items);
  }

  severity(alert: any) {
    return Number(alert.stockActuel || 0) <= 0 ? 'Rupture' : 'Sous seuil';
  }

  isLow(product: any) {
    return Number(product.stockActuel || 0) <= Number(product.stockMinimum || 0);
  }

  downloadReport(format: 'csv' | 'xlsx' | 'pdf') {
    this.api.downloadReport('stock', format).subscribe({
      next: blob => this.saveBlob(blob, `rapport-stock.${format}`),
      error: () => this.error = 'Impossible de telecharger le rapport stock.'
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
