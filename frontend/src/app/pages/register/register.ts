import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Option, errorMessage } from '../../core/api';
import { AuthApi } from '../../core/auth-api';

@Component({
  selector: 'app-register',
  imports: [FormsModule, RouterLink],
  template: `
    <main class="auth-page">
      <section class="auth-card">
        <div class="auth-brand">SkillSwap</div>
        <h1>Create your account</h1>
        <p class="auth-sub">Join your university community of helpers.</p>
        <form (ngSubmit)="submit()">
          <label class="auth-field"><span>University email</span>
            <input type="email" name="email" [(ngModel)]="email" placeholder="name@alexu.edu.eg" required />
          </label>
          <label class="auth-field"><span>Password (min 8 characters)</span>
            <input type="password" name="password" [(ngModel)]="password" minlength="8" required />
          </label>
          <label class="auth-field"><span>Full name</span>
            <input name="fullName" [(ngModel)]="fullName" required />
          </label>
          <label class="auth-field"><span>Department</span>
            <select name="department" [(ngModel)]="departmentId" required>
              <option [ngValue]="null" disabled>Choose...</option>
              @for (d of departments(); track d.id) {
                <option [ngValue]="d.id">{{ d.name }}</option>
              }
            </select>
          </label>
          <label class="auth-field"><span>Year of study</span>
            <input type="number" name="year" [(ngModel)]="year" min="1" max="6" required />
          </label>
          @if (error()) { <p class="auth-alert error">{{ error() }}</p> }
          <button type="submit" class="auth-btn" [disabled]="busy()">
            {{ busy() ? 'Creating...' : 'Register' }}
          </button>
        </form>
        <div class="auth-links"><span>Already have an account?</span><a routerLink="/login">Log in</a></div>
      </section>
    </main>
  `,
})
export class Register implements OnInit {
  private readonly api = inject(AuthApi);
  private readonly router = inject(Router);

  departments = signal<Option[]>([]);
  error = signal('');
  busy = signal(false);

  email = '';
  password = '';
  fullName = '';
  departmentId: number | null = null;
  year: number | null = null;

  ngOnInit() {
    this.api.departments().subscribe({
      next: (d) => {
        this.departments.set(d);
        if (d.length === 0) {
          this.error.set('The department list is empty. Run database/skillswap_schema.sql on the database first.');
        }
      },
      error: (e) => this.error.set(errorMessage(e)),
    });
  }

  submit() {
    if (this.departmentId === null || this.year === null) {
      this.error.set('Please fill in all fields.');
      return;
    }
    this.busy.set(true);
    this.error.set('');
    this.api.register({
      email: this.email, password: this.password, fullName: this.fullName,
      departmentId: this.departmentId, yearOfStudy: this.year,
    }).subscribe({
      next: () => this.router.navigate(['/verify'], { queryParams: { email: this.email, new: 1 } }),
      error: (e) => { this.error.set(errorMessage(e)); this.busy.set(false); },
    });
  }
}