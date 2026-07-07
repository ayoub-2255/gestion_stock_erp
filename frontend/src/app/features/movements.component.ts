import { Component, OnInit } from '@angular/core';
import { NgClass, NgFor, NgIf } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService, UserAccount } from '../core/api.service';
import { displayLabel, movementTypeOptions, statusTone } from '../core/display-labels';
import { AuthService } from '../core/auth.service';

@Component({
  standalone: true,
  imports: [NgClass, NgFor, NgIf, ReactiveFormsModule],
  template: `
    <div class="erp-section-head">
      <div>
        <span class="erp-kicker">Stock</span>
        <h2 class="erp-title">Mouvements</h2>
        <p class="erp-subtitle">Enregistrez une entree, sortie ou correction, puis consultez l historique.</p>
      </div>
      <button class="erp-button-primary" (click)="formOpen = true" *ngIf="!formOpen">Nouveau mouvement</button>
    </div>

    <div class="mb-4 grid gap-3">
      <div class="erp-alert-success" *ngIf="success">{{ success }}</div>
      <div class="erp-alert-danger" *ngIf="error">{{ error }}</div>
    </div>

    <section class="grid gap-4">
      <div class="erp-panel" *ngIf="formOpen">
        <div class="mb-4 flex items-start justify-between gap-3">
          <div>
            <h3 class="text-lg font-black text-slate-950">Nouveau mouvement</h3>
            <p class="mt-1 text-sm text-slate-500">Choisissez un produit en stock; le niveau sera ajuste automatiquement.</p>
          </div>
          <button class="erp-button" (click)="closeForm()">Fermer</button>
        </div>
        <form class="grid gap-3 md:grid-cols-2 xl:grid-cols-3" [formGroup]="movementForm" (ngSubmit)="addMovement()">
          <label><span class="erp-label">Type</span>
            <select class="erp-select" formControlName="type">
              <option *ngFor="let option of movementTypeOptions" [value]="option.value">{{ option.label }}</option>
            </select>
          </label>
          <label><span class="erp-label">Produit</span>
            <select class="erp-select" formControlName="productId">
              <option [ngValue]="null">Produit libre</option>
              <option *ngFor="let p of products" [ngValue]="p.id">{{ p.reference }} - {{ p.designation }}</option>
            </select>
          </label>
          <label><span class="erp-label">Produit libre</span><input class="erp-input" formControlName="produit"></label>
          <label><span class="erp-label">Quantite</span><input class="erp-input" type="number" formControlName="quantite"></label>
          <label><span class="erp-label">Utilisateur</span>
            <select class="erp-select" formControlName="utilisateur">
              <option *ngFor="let user of users" [value]="user.email">{{ user.nom }} - {{ user.role }}</option>
            </select>
          </label>
          <button class="erp-button-primary md:col-span-2 xl:col-span-3" [disabled]="movementForm.invalid || savingMovement">Enregistrer mouvement</button>
        </form>
      </div>

      <div class="erp-panel">
        <div class="mb-4 flex items-center justify-between gap-3">
          <div>
            <h3 class="text-lg font-black text-slate-950">Historique mouvements</h3>
            <p class="text-sm text-slate-500">{{ movements.length }} mouvement(s)</p>
          </div>
          <button class="erp-button" (click)="load()">Actualiser</button>
        </div>
        <div class="erp-table-wrap">
          <table class="erp-table">
            <thead><tr><th>Type</th><th>Produit</th><th>Quantite</th><th>Date</th><th>Utilisateur</th></tr></thead>
            <tbody>
              <tr *ngFor="let m of movements">
                <td><span class="erp-badge" [ngClass]="statusTone(m.type)">{{ displayLabel(m.type) }}</span></td>
                <td>{{ m.produit || '-' }}</td>
                <td>{{ m.quantite }}</td>
                <td>{{ m.date }}</td>
                <td>{{ m.utilisateur || '-' }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <p class="erp-empty mt-4" *ngIf="!movements.length">Aucun mouvement enregistre.</p>
      </div>
    </section>
  `
})
export class MovementsComponent implements OnInit {
  movementTypeOptions = movementTypeOptions;
  displayLabel = displayLabel;
  statusTone = statusTone;
  movements: any[] = [];
  products: any[] = [];
  users: UserAccount[] = [];
  formOpen = false;
  savingMovement = false;
  success = '';
  error = '';

  movementForm = this.fb.group({
    type: ['ENTREE', Validators.required],
    productId: [null as number | null],
    produit: [''],
    quantite: [1, [Validators.required, Validators.min(1)]],
    utilisateur: ['']
  });

  constructor(private api: ApiService, private fb: FormBuilder, private auth: AuthService) {}

  ngOnInit() {
    this.load();
  }

  load() {
    this.api.movements().subscribe(items => this.movements = items);
    this.api.products().subscribe(items => this.products = items);
    this.api.activeUsers().subscribe(items => {
      this.users = items;
      if (!this.movementForm.value.utilisateur && items.length) {
        this.movementForm.patchValue({ utilisateur: this.auth.currentUser()?.email ?? items[0].email });
      }
    });
  }

  addMovement() {
    this.savingMovement = true;
    this.clearMessages();
    this.api.addMovement(this.movementForm.getRawValue()).subscribe({
      next: movement => {
        this.movements = [movement, ...this.movements];
        this.success = 'Mouvement enregistre et stock produit actualise.';
        this.savingMovement = false;
        this.closeForm();
        this.load();
      },
      error: err => {
        this.error = err?.error?.message || 'Impossible d enregistrer le mouvement.';
        this.savingMovement = false;
      }
    });
  }

  closeForm() {
    this.formOpen = false;
    this.movementForm.reset({ type: 'ENTREE', productId: null, produit: '', quantite: 1, utilisateur: this.auth.currentUser()?.email ?? this.users[0]?.email ?? '' });
  }

  private clearMessages() {
    this.success = '';
    this.error = '';
  }
}
