import { NgIf } from '@angular/common';
import { Component } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';

@Component({
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, NgIf],
  template: `
    <section class="erp-auth-shell">
      <aside class="erp-auth-brand">
        <div>
          <div class="grid h-12 w-12 place-items-center rounded-md bg-white text-sm font-black text-slate-950">AMP</div>
          <h1 class="mt-6 text-3xl font-black">Recuperation</h1>
          <p class="mt-3 max-w-md text-sm leading-6 text-slate-300">Recevez un code de réinitialisation et définissez un nouveau mot de passe.</p>
        </div>
      </aside>
      <div class="erp-auth-panel">
        <div class="erp-auth-card">
          <div class="mb-7 text-center">
            <div class="mx-auto grid h-12 w-12 place-items-center rounded-md bg-slate-950 text-sm font-black text-white">AMP</div>
            <span class="erp-kicker">Mot de passe</span>
            <h1 class="erp-title">Mot de passe oublie</h1>
            <p class="erp-subtitle">Recevez un code sécurisé et choisissez un nouveau mot de passe.</p>
          </div>

          <form class="grid gap-4" [formGroup]="requestForm" (ngSubmit)="requestReset()" *ngIf="!resetToken">
            <label><span class="erp-label">Email du compte</span><input class="erp-input min-h-11 text-base" autocomplete="email" formControlName="email"></label>
            <div class="erp-alert-danger" *ngIf="error">{{ error }}</div>
            <button class="erp-button-primary min-h-11 w-full text-base" [disabled]="requestForm.invalid || loading">{{ loading ? 'Generation...' : 'Generer un code' }}</button>
          </form>

          <form class="grid gap-4" [formGroup]="resetForm" (ngSubmit)="resetPassword()" *ngIf="resetToken">
            <div class="rounded-md border border-blue-100 bg-blue-50 p-4 text-sm">
              <span class="block font-black text-blue-900">Code de réinitialisation généré</span>
              <code class="mt-2 block break-all rounded-md bg-white p-3 text-xs font-bold text-blue-700">{{ resetToken }}</code>
            </div>
            <label><span class="erp-label">Code</span><input class="erp-input min-h-11 text-base" formControlName="token"></label>
            <label><span class="erp-label">Nouveau mot de passe</span><input class="erp-input min-h-11 text-base" type="password" autocomplete="new-password" formControlName="password"></label>
            <div class="erp-alert-success" *ngIf="message">{{ message }}</div>
            <div class="erp-alert-danger" *ngIf="error">{{ error }}</div>
            <button class="erp-button-primary min-h-11 w-full text-base" [disabled]="resetForm.invalid || loading">{{ loading ? 'Validation...' : 'Reinitialiser' }}</button>
          </form>

          <div class="mt-6 flex items-center justify-between border-t border-slate-200 pt-5 text-sm">
            <span class="font-semibold text-slate-500">Retour a la connexion</span>
            <a routerLink="/login" class="font-black text-blue-700 hover:text-blue-900">Se connecter</a>
          </div>
        </div>
      </div>
    </section>
  `
})
export class ForgotPasswordComponent {
  loading = false;
  error = '';
  message = '';
  resetToken = '';
  requestForm = this.fb.group({
    email: ['', [Validators.required, Validators.email]]
  });
  resetForm = this.fb.group({
    token: ['', Validators.required],
    password: ['', [Validators.required, Validators.minLength(6)]]
  });

  constructor(private fb: FormBuilder, private auth: AuthService) {}

  requestReset() {
    if (this.requestForm.invalid) return;
    this.loading = true;
    this.error = '';
    this.message = '';
    const email = this.requestForm.getRawValue().email!.trim();
    this.auth.forgotPassword(email).subscribe({
      next: response => {
        this.resetToken = response.resetToken || '';
        this.resetForm.patchValue({ token: this.resetToken });
        this.message = response.message;
        this.loading = false;
      },
      error: err => {
        this.error = this.errorMessage(err, 'Impossible de generer le code.');
        this.loading = false;
      }
    });
  }

  resetPassword() {
    if (this.resetForm.invalid) return;
    this.loading = true;
    this.error = '';
    this.message = '';
    const value = this.resetForm.getRawValue();
    this.auth.resetPassword(value.token!.trim(), value.password!.trim()).subscribe({
      next: response => {
        this.message = response.message;
        this.loading = false;
      },
      error: err => {
        this.error = this.errorMessage(err, 'Impossible de reinitialiser le mot de passe.');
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
