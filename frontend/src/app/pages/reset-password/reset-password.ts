import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { errorMessage } from '../../core/api';
import { AuthApi } from '../../core/auth-api';

@Component({
  selector: 'app-reset-password',
  imports: [FormsModule, RouterLink],
  template: `
    <main class="auth-page">
      <section class="auth-card">
        <div class="auth-brand">SkillSwap</div>
        <h1>Reset password</h1>
        @if (step() === 1) {
          <p class="auth-sub">We will send a 6-digit code to your university email.</p>
          <form (ngSubmit)="sendCode()">
            <label class="auth-field"><span>University email</span>
              <input type="email" name="email" [(ngModel)]="email" placeholder="name@alexu.edu.eg" required />
            </label>
            @if (error()) { <p class="auth-alert error">{{ error() }}</p> }
            <button type="submit" class="auth-btn" [disabled]="busy()">Send code</button>
          </form>
        } @else {
          <p class="auth-sub">Enter the code for {{ email }} and choose a new password.</p>
          <form (ngSubmit)="reset()">
            <label class="auth-field auth-code"><span>Code</span>
              <input name="code" [(ngModel)]="code" maxlength="6" inputmode="numeric" placeholder="000000" required />
            </label>
            <label class="auth-field"><span>New password (min 8 characters)</span>
              <input type="password" name="newPassword" [(ngModel)]="newPassword" minlength="8" required />
            </label>
            @if (info()) { <p class="auth-alert success">{{ info() }}</p> }
            @if (error()) { <p class="auth-alert error">{{ error() }}</p> }
            <button type="submit" class="auth-btn" [disabled]="busy()">Change password</button>
          </form>
          <button type="button" class="auth-btn secondary" (click)="sendCode()">Resend code</button>
        }
        <div class="auth-links"><a routerLink="/login">Back to login</a></div>
      </section>
    </main>
  `,
})
export class ResetPassword {
  private readonly api = inject(AuthApi);
  private readonly router = inject(Router);

  step = signal(1);
  error = signal('');
  info = signal('');
  busy = signal(false);

  email = '';
  code = '';
  newPassword = '';

  sendCode() {
    this.busy.set(true);
    this.error.set('');
    this.info.set('');
    this.api.forgot(this.email).subscribe({
      next: (r) => { this.info.set(r.message); this.step.set(2); this.busy.set(false); },
      error: (e) => { this.error.set(errorMessage(e)); this.busy.set(false); },
    });
  }

  reset() {
    this.busy.set(true);
    this.error.set('');
    this.api.reset(this.email, this.code.trim(), this.newPassword).subscribe({
      next: () => this.router.navigate(['/login'], { queryParams: { reset: 1 } }),
      error: (e) => { this.error.set(errorMessage(e)); this.busy.set(false); },
    });
  }
}