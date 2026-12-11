import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { PRIORITIES, Priority, errorMessage } from '../models';
import { ApiService } from '../services/api.service';

@Component({
  selector: 'app-ticket-new',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <div class="card">
      <h1>Raise a support ticket</h1>
      <form [formGroup]="form" (ngSubmit)="submit()">
        <label>Title <input formControlName="title" maxlength="150" /></label>
        <label>Category
          <select formControlName="category">
            @for (c of categories; track c) { <option [value]="c">{{ c }}</option> }
          </select>
        </label>
        <label>Priority
          <select formControlName="priority">
            @for (p of priorities; track p) { <option [value]="p">{{ p }} (resolve within {{ slaHours[p] }}h)</option> }
          </select>
        </label>
        <label>Describe the problem
          <textarea formControlName="description" rows="6" maxlength="2000"></textarea>
        </label>
        @if (error()) { <p class="error">{{ error() }}</p> }
        <div class="actions">
          <button type="submit" [disabled]="form.invalid || saving()">Submit ticket</button>
          <a routerLink="/tickets">Cancel</a>
        </div>
      </form>
    </div>
  `,
})
export class TicketNewComponent {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);

  readonly priorities = PRIORITIES;
  readonly categories = ['Login', 'Billing', 'Account', 'Orders', 'Technical', 'Other'];
  readonly slaHours: Record<Priority, number> = { URGENT: 4, HIGH: 8, MEDIUM: 24, LOW: 72 };
  readonly saving = signal(false);
  readonly error = signal('');

  readonly form = this.fb.nonNullable.group({
    title: ['', Validators.required],
    category: ['Technical', Validators.required],
    priority: ['MEDIUM' as Priority, Validators.required],
    description: ['', Validators.required],
  });

  submit(): void {
    this.saving.set(true);
    this.api.createTicket(this.form.getRawValue()).subscribe({
      next: (ticket) => this.router.navigate(['/tickets', ticket.id]),
      error: (err) => {
        this.saving.set(false);
        this.error.set(errorMessage(err));
      },
    });
  }
}
