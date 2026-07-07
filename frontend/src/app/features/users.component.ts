import { Component, OnInit } from '@angular/core';
import { DatePipe, NgFor, NgIf } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService, UserAccount } from '../core/api.service';

@Component({
  standalone: true,
  imports: [DatePipe, FormsModule, NgFor, NgIf],
  template: `
    <div class="erp-section-head">
      <div>
        <span class="erp-kicker">Administration</span>
        <h2 class="erp-title">Utilisateurs</h2>
        <p class="erp-subtitle">Gerez les roles et l activation des comptes.</p>
      </div>
      <button class="erp-button" (click)="load()">Actualiser</button>
    </div>

    <div class="mb-4 grid gap-3">
      <div class="erp-alert-success" *ngIf="success">{{ success }}</div>
      <div class="erp-alert-danger" *ngIf="error">{{ error }}</div>
    </div>

    <section class="erp-panel">
      <div class="erp-table-wrap">
        <table class="erp-table">
          <thead><tr><th>Nom</th><th>Email</th><th>Role</th><th>Actif</th><th>Derniere connexion</th><th>Action</th></tr></thead>
          <tbody>
            <tr *ngFor="let user of users">
              <td class="font-black text-slate-950">{{ user.nom }}</td>
              <td>{{ user.email }}</td>
              <td>
                <select class="erp-select mt-0" [(ngModel)]="user.role">
                  <option value="ADMINISTRATEUR">Administrateur</option>
                  <option value="COMMERCIAL">Commercial</option>
                  <option value="RESPONSABLE_STOCK">Responsable stock</option>
                </select>
              </td>
              <td>
                <label class="flex items-center gap-2 text-sm font-semibold">
                  <input type="checkbox" [(ngModel)]="user.actif">
                  Actif
                </label>
              </td>
              <td>{{ user.lastLoginAt ? (user.lastLoginAt | date:'short') : '-' }}</td>
              <td><button class="erp-button-primary" (click)="save(user)">Enregistrer</button></td>
            </tr>
          </tbody>
        </table>
      </div>
      <p class="erp-empty mt-4" *ngIf="!users.length">Aucun utilisateur.</p>
    </section>
  `
})
export class UsersComponent implements OnInit {
  users: UserAccount[] = [];
  success = '';
  error = '';

  constructor(private api: ApiService) {}

  ngOnInit() {
    this.load();
  }

  load() {
    this.success = '';
    this.error = '';
    this.api.adminUsers().subscribe({
      next: users => this.users = users,
      error: err => this.error = err?.error?.message || 'Impossible de charger les utilisateurs.'
    });
  }

  save(user: UserAccount) {
    this.success = '';
    this.error = '';
    this.api.updateUser(user.id, { role: user.role, actif: user.actif }).subscribe({
      next: updated => {
        this.users = this.users.map(item => item.id === updated.id ? updated : item);
        this.success = 'Utilisateur mis a jour.';
      },
      error: err => this.error = err?.error?.message || 'Impossible de mettre a jour l utilisateur.'
    });
  }
}
