import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { STATUSES, Ticket, TicketStatus, errorMessage } from '../models';
import { ApiService } from '../services/api.service';
import { AuthService } from '../services/auth.service';

@Component({
  selector: 'app-ticket-list',
  standalone: true,
  imports: [DatePipe, FormsModule, RouterLink],
  template: `
    <div class="page-header">
      <h1>{{ heading() }}</h1>
      @if (auth.hasRole('CUSTOMER')) {
        <a routerLink="/tickets/new" class="button">+ New ticket</a>
      }
    </div>

    <label class="inline">
      Status
      <select [(ngModel)]="statusFilter" (ngModelChange)="load()">
        <option value="">All</option>
        @for (s of statuses; track s) {
          <option [value]="s">{{ s }}</option>
        }
      </select>
    </label>

    @if (error()) {
      <p class="error">{{ error() }}</p>
    }

    @if (tickets().length === 0 && !loading()) {
      <p class="muted">No tickets to show.</p>
    } @else {
      <table>
        <thead>
          <tr>
            <th>#</th><th>Title</th><th>Priority</th><th>Status</th>
            <th>{{ auth.hasRole('CUSTOMER') ? 'Agent' : 'Customer' }}</th><th>SLA due</th>
          </tr>
        </thead>
        <tbody>
          @for (t of tickets(); track t.id) {
            <tr [class.overdue]="t.overdue">
              <td>{{ t.id }}</td>
              <td><a [routerLink]="['/tickets', t.id]">{{ t.title }}</a></td>
              <td><span class="badge priority-{{ t.priority }}">{{ t.priority }}</span></td>
              <td><span class="badge status-{{ t.status }}">{{ t.status }}</span></td>
              <td>{{ auth.hasRole('CUSTOMER') ? (t.agentName ?? 'Unassigned') : t.customerName }}</td>
              <td>
                {{ t.slaDueAt | date: 'dd MMM, HH:mm' }}
                @if (t.slaBreached) { <span class="badge breach">SLA breached</span> }
              </td>
            </tr>
          }
        </tbody>
      </table>
    }
  `,
})
export class TicketListComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly auth = inject(AuthService);

  readonly statuses = STATUSES;
  readonly tickets = signal<Ticket[]>([]);
  readonly loading = signal(false);
  readonly error = signal('');
  statusFilter: TicketStatus | '' = '';

  heading(): string {
    switch (this.auth.user()?.role) {
      case 'AGENT':
        return 'My assigned tickets';
      case 'QA':
        return 'Resolved and closed tickets';
      default:
        return 'My tickets';
    }
  }

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.getTickets(this.statusFilter).subscribe({
      next: (tickets) => {
        this.tickets.set(tickets);
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(errorMessage(err));
        this.loading.set(false);
      },
    });
  }
}
