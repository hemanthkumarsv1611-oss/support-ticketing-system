import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { errorMessage } from '../models';
import { AuthService } from '../services/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <div class="card narrow">
      <h1>Sign in</h1>
      <form [formGroup]="form" (ngSubmit)="submit()">
        <label>Email <input type="email" formControlName="email" autocomplete="username" /></label>
        <label>Password <input type="password" formControlName="password" autocomplete="current-password" /></label>
        @if (error()) {
          <p class="error">{{ error() }}</p>
        }
        <button type="submit" [disabled]="form.invalid || loading()">
          {{ loading() ? 'Signing in...' : 'Sign in' }}
        </button>
      </form>
      <p class="muted">New customer? <a routerLink="/register">Create an account</a></p>

      <h3>Demo accounts (password: <code>password</code>)</h3>
      <ul class="demo-list">
        @for (demo of demoUsers; track demo.email) {
          <li><button type="button" class="link" (click)="fill(demo.email)">{{ demo.email }}</button> {{ demo.role }}</li>
        }
      </ul>
    </div>
  `,
})
export class LoginComponent {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly loading = signal(false);
  readonly error = signal('');

  readonly form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required],
  });

  readonly demoUsers = [
    { email: 'ravi@customer.com', role: 'Customer' },
    { email: 'anita@helpdesk.com', role: 'Agent' },
    { email: 'vikram@helpdesk.com', role: 'Agent' },
    { email: 'qa@helpdesk.com', role: 'QA reviewer' },
  ];

  fill(email: string): void {
    this.form.setValue({ email, password: 'password' });
  }

  submit(): void {
    const { email, password } = this.form.getRawValue();
    this.loading.set(true);
    this.error.set('');
    this.auth.login(email, password).subscribe({
      next: (user) => this.router.navigate([user.role === 'CUSTOMER' ? '/tickets' : '/dashboard']),
      error: (err) => {
        this.loading.set(false);
        this.error.set(err.status === 401 ? 'Wrong email or password' : errorMessage(err));
      },
    });
  }
}
