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
          <h1 class="mt-6 text-3xl font-black">AMP Stock</h1>
          <p class="mt-3 max-w-md text-sm leading-6 text-slate-300">Gestion commerciale, stock, finance et assistant IA pour les équipes opérationnelles.</p>
        </div>
        <div class="rounded-md border border-white/10 bg-white/5 p-4 text-sm text-slate-300">
          Données centralisées, accès sécurisé et pilotage en temps réel.
        </div>
      </aside>
      <div class="erp-auth-panel">
        <form class="erp-auth-card" [formGroup]="form" (ngSubmit)="submit()">
          <div class="mb-7 text-center">
            <div class="mx-auto grid h-12 w-12 place-items-center rounded-md bg-slate-950 text-sm font-black text-white">AMP</div>
            <span class="erp-kicker">Connexion</span>
            <h1 class="erp-title">AMP Stock</h1>
            <p class="erp-subtitle">Connectez-vous a votre espace de gestion.</p>
          </div>

          <div class="grid gap-4">
            <label>
              <span class="erp-label">Email</span>
              <input class="erp-input min-h-11 text-base" autocomplete="email" formControlName="email">
            </label>

            <label>
              <span class="erp-label">Mot de passe</span>
              <div class="flex gap-2">
                <input class="erp-input min-h-11 flex-1 text-base" autocomplete="current-password" [type]="showPassword ? 'text' : 'password'" formControlName="password">
                <button class="erp-button min-h-11" type="button" (click)="showPassword = !showPassword">{{ showPassword ? 'Masquer' : 'Voir' }}</button>
              </div>
            </label>

            <div class="erp-alert-danger" *ngIf="error">{{ error }}</div>

            <button class="erp-button-primary min-h-11 w-full text-base" [disabled]="form.invalid || loading">{{ loading ? 'Connexion...' : 'Se connecter' }}</button>
          </div>

          <div class="mt-4 flex flex-wrap items-center justify-between gap-3 text-sm">
            <a routerLink="/forgot-password" class="font-semibold text-slate-500 hover:text-slate-950">Mot de passe oublie ?</a>
            <a routerLink="/register" class="font-black text-blue-700 hover:text-blue-900">Creer un compte</a>
          </div>

          <div class="mt-6 rounded-md border border-slate-200 bg-slate-50 px-4 py-3 text-sm">
            <span class="font-semibold text-slate-600">Compte administrateur:</span>
            <span class="ml-1 font-mono text-xs font-bold text-slate-500">admin@erp.local / admin123</span>
          </div>
        </form>
      </div>
    </section>
  `
})
export class LoginComponent {
  loading = false;
  showPassword = false;
  error = '';
  form = this.fb.group({
    email: ['admin@erp.local', [Validators.required, Validators.email]],
    password: ['admin123', Validators.required]
  });

  constructor(private fb: FormBuilder, private auth: AuthService, private router: Router) {}

  submit() {
    if (this.form.invalid) return;
    this.loading = true;
    this.error = '';
    const { email, password } = this.form.getRawValue();
    this.auth.login(email!.trim(), password!.trim()).subscribe({
      next: response => this.router.navigateByUrl(response.mustChangePassword ? '/profil' : this.auth.homeUrl()),
      error: err => {
        this.error = this.errorMessage(err, 'Identifiants invalides');
        this.loading = false;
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
