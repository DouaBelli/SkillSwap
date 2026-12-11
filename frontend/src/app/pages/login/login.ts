import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { errorMessage } from '../../core/api';
import { AuthApi } from '../../core/auth-api';
import { Session } from '../../core/session';

@Component({
  selector: 'app-login',
  imports: [FormsModule, RouterLink],
  template: `
    <main class="auth-page">
      <section class="auth-card">
        <div class="auth-brand">SkillSwap</div>
        <h1>Welcome back</h1>
        <p class="auth-sub">Log in to find help or volunteer your skills.</p>

        @if (verified) {
          <p class="auth-alert success">Email verified. You can log in now.</p>
        }
        @if (reset) {
          <p class="auth-alert success">Password changed. Please log in.</p>
        }

        <form (ngSubmit)="submit()">
          <label class="auth-field">
            <span>University email</span>
            <input type="email" name="email" [(ngModel)]="email"
                   placeholder="name@alexu.edu.eg" autocomplete="email" required />
          </label>

          <label class="auth-field">
            <span>Password</span>
            <div class="auth-password">
              <input [type]="showPassword() ? 'text' : 'password'" name="password"
                     [(ngModel)]="password" placeholder="Your password"
                     autocomplete="current-password" required />
              <button type="button" class="auth-toggle" (click)="showPassword.set(!showPassword())">
                {{ showPassword() ? 'Hide' : 'Show' }}
              </button>
            </div>
          </label>

          @if (error()) {
            <p class="auth-alert error">{{ error() }}</p>
          }

          <button type="submit" class="auth-btn" [disabled]="busy()">
            {{ busy() ? 'Logging in...' : 'Log in' }}
          </button>
        </form>

        <div class="auth-links">
          <a routerLink="/reset-password">Forgot password?</a>
          <a routerLink="/register">Create an account</a>
        </div>
      </section>
    </main>
  `,
})
export class Login {
  private readonly api = inject(AuthApi);
  private readonly session = inject(Session);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  verified = !!this.route.snapshot.queryParamMap.get('verified');
  reset = !!this.route.snapshot.queryParamMap.get('reset');

  email = '';
  password = '';
  error = signal('');
  busy = signal(false);
  showPassword = signal(false);

  submit() {
    this.busy.set(true);
    this.error.set('');
    this.api.login(this.email, this.password).subscribe({
      next: (r) => {
        this.session.setSession(r.token, r.fullName, r.role);
        this.busy.set(false);
        this.router.navigate([r.role === 'ADMIN' ? '/admin' : '/offers']);
      },
      error: (e) => {
        if (e instanceof HttpErrorResponse && e.error?.message === 'NOT_VERIFIED') {
          this.router.navigate(['/verify'], { queryParams: { email: this.email } });
        } else {
          this.error.set(errorMessage(e));
        }
        this.busy.set(false);
      },
    });
  }
}