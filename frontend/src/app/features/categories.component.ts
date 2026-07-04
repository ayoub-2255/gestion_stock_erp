import { Component, OnInit } from '@angular/core';
import { NgFor, NgIf } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../core/api.service';

@Component({
  standalone: true,
  imports: [NgFor, NgIf, ReactiveFormsModule],
  template: `
    <div class="erp-section-head">
      <div>
        <span class="erp-kicker">Catalogue</span>
        <h2 class="erp-title">Categories</h2>
        <p class="erp-subtitle">Organisez les familles produits dans une page simple et separee.</p>
      </div>
      <button class="erp-button-primary" (click)="formOpen = true" *ngIf="!formOpen">Ajouter categorie</button>
    </div>

    <div class="mb-4 grid gap-3">
      <div class="erp-alert-success" *ngIf="success">{{ success }}</div>
      <div class="erp-alert-danger" *ngIf="error">{{ error }}</div>
    </div>

    <section class="grid gap-4">
      <div class="erp-panel" *ngIf="formOpen">
        <div class="mb-4 flex items-start justify-between gap-3">
          <div>
            <h3 class="text-lg font-black text-slate-950">Nouvelle categorie</h3>
            <p class="mt-1 text-sm text-slate-500">Ajoutez uniquement les informations utiles pour classer le catalogue.</p>
          </div>
          <button class="erp-button" (click)="closeForm()">Fermer</button>
        </div>
        <form class="grid gap-3 md:grid-cols-[1fr_1.5fr_auto]" [formGroup]="categoryForm" (ngSubmit)="addCategory()">
          <input class="erp-input mt-0" placeholder="Nom de la categorie" formControlName="nom">
          <input class="erp-input mt-0" placeholder="Description" formControlName="description">
          <button class="erp-button-primary" [disabled]="categoryForm.invalid || savingCategory">Enregistrer</button>
        </form>
      </div>

      <div class="erp-panel">
        <div class="mb-4 flex items-center justify-between gap-3">
          <div>
            <h3 class="text-lg font-black text-slate-950">Liste des categories</h3>
            <p class="text-sm text-slate-500">{{ categories.length }} categorie(s)</p>
          </div>
        </div>
        <div class="grid gap-2 md:grid-cols-2 xl:grid-cols-3">
          <div class="flex items-center justify-between gap-3 rounded-md border border-slate-200 bg-slate-50 p-3" *ngFor="let c of categories">
            <div class="min-w-0">
              <strong class="block truncate text-sm text-slate-950">{{ c.nom }}</strong>
              <small class="block truncate text-xs text-slate-500">{{ c.description || 'Sans description' }}</small>
            </div>
            <button class="erp-button-danger" (click)="deleteCategory(c.id)">Supprimer</button>
          </div>
        </div>
        <p class="erp-empty mt-4" *ngIf="!categories.length">Aucune categorie enregistree.</p>
      </div>
    </section>
  `
})
export class CategoriesComponent implements OnInit {
  categories: any[] = [];
  formOpen = false;
  savingCategory = false;
  success = '';
  error = '';

  categoryForm = this.fb.group({
    nom: ['', Validators.required],
    description: ['']
  });

  constructor(private api: ApiService, private fb: FormBuilder) {}

  ngOnInit() {
    this.load();
  }

  load() {
    this.clearMessages();
    this.api.categories().subscribe({
      next: categories => this.categories = categories,
      error: () => this.error = 'Impossible de charger les categories.'
    });
  }

  addCategory() {
    this.savingCategory = true;
    this.clearMessages();
    this.api.addCategory(this.categoryForm.getRawValue()).subscribe({
      next: category => {
        this.categories = [...this.categories, category].sort((a, b) => a.nom.localeCompare(b.nom));
        this.categoryForm.reset();
        this.formOpen = false;
        this.success = 'Categorie ajoutee.';
        this.savingCategory = false;
      },
      error: err => {
        this.error = err?.error?.message || 'Impossible d ajouter la categorie.';
        this.savingCategory = false;
      }
    });
  }

  deleteCategory(id: number) {
    this.clearMessages();
    this.api.deleteCategory(id).subscribe({
      next: () => {
        this.categories = this.categories.filter(c => c.id !== id);
        this.success = 'Categorie supprimee.';
      },
      error: err => this.error = err?.error?.message || 'Impossible de supprimer une categorie utilisee.'
    });
  }

  closeForm() {
    this.formOpen = false;
    this.categoryForm.reset();
  }

  private clearMessages() {
    this.success = '';
    this.error = '';
  }
}
