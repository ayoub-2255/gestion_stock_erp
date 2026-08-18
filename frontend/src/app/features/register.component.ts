import { NgIf } from '@angular/common';
import { Component } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';

@Component({
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, NgIf],
  template: `
    <section class="erp-auth-shell">
      <aside class="erp-auth-brand">
        <div>
          <div class="grid h-12 w-12 place-items-center rounded-md bg-white text-sm font-black text-slate-950">AMP</div>
          <h1 class="mt-6 text-3xl font-black">Creer un acces</h1>
          <p class="mt-3 max-w-md text-sm leading-6 text-slate-300">Les comptes crees depuis cette page sont enregistres dans PostgreSQL et connectes immediatement.</p>
        </div>
      </aside>
      <div class="erp-auth-panel">
        <div class="erp-auth-card">
          <div class="mb-7 text-center">
            <div class="mx-auto grid h-12 w-12 place-items-center rounded-md bg-slate-950 text-sm font-black text-white">AMP</div>
            <span class="erp-kicker">Compte utilisateur</span>
            <h1 class="erp-title">Creer un compte</h1>
            <p class="erp-subtitle">Votre acces ERP sera actif immediatement.</p>
          </div>

          <form class="grid gap-4" [formGroup]="form" (ngSubmit)="submit()">
            <label><span class="erp-label">Nom complet</span><input class="erp-input min-h-11 text-base" formControlName="nom"></label>
            <label><span class="erp-label">Email</span><input class="erp-input min-h-11 text-base" autocomplete="email" formControlName="email"></label>
            <label><span class="erp-label">Mot de passe</span>
              <div class="flex gap-2">
                <input class="erp-input min-h-11 flex-1 text-base" autocomplete="new-password" [type]="showPassword ? 'text' : 'password'" formControlName="password">
                <button class="erp-button min-h-11" type="button" (click)="showPassword = !showPassword">{{ showPassword ? 'Masquer' : 'Voir' }}</button>
              </div>
            </label>

            <div class="erp-alert-danger" *ngIf="error">{{ error }}</div>
            <button class="erp-button-primary min-h-11 w-full text-base" [disabled]="form.invalid || saving">{{ saving ? 'Creation...' : 'Creer le compte' }}</button>
          </form>

          <div class="mt-6 flex items-center justify-between border-t border-slate-200 pt-5 text-sm">
            <a routerLink="/login" class="font-black text-blue-700 hover:text-blue-900">Deja un compte ? Se connecter</a>
          </div>
        </div>
      </div>
    </section>
  `
})
export class RegisterComponent {
  saving = false;
  showPassword = false;
  error = '';
  form = this.fb.group({
    nom: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(6)]]
  });

  constructor(private fb: FormBuilder, private auth: AuthService, private router: Router) {}

  submit() {
    if (this.form.invalid) return;
    this.saving = true;
    this.error = '';
    const value = this.form.getRawValue();
    this.auth.register(value.nom!.trim(), value.email!.trim(), value.password!.trim()).subscribe({
      next: () => this.router.navigateByUrl(this.auth.homeUrl()),
      error: err => {
        this.error = this.errorMessage(err, 'Impossible de creer le compte.');
        this.saving = false;
      }
    });
  }

  private errorMessage(err: any, fallback: string): string {
    if (err?.status === 0) {
      return 'Backend indisponible. Demarrez Spring Boot sur le port 8080.';
    }
    if (err?.error?.message) {
      return err.error.message;
    }
    if (typeof err?.error === 'string') {
      try {
        return JSON.parse(err.error).message || fallback;
      } catch {
        return err.error || fallback;
      }
    }
    return fallback;
  }
}
