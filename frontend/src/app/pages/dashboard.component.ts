import { Component, OnInit, inject, signal } from '@angular/core';
import { Dashboard, STATUSES, errorMessage } from '../models';
import { ApiService } from '../services/api.service';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  template: `
    <h1>Support operations dashboard</h1>
    @if (error()) { <p class="error">{{ error() }}</p> }

    @if (data(); as d) {
      <div class="stats">
        <div class="stat"><span class="value">{{ d.totalTickets }}</span><span class="label">Total tickets</span></div>
        <div class="stat"><span class="value">{{ d.activeTickets }}</span><span class="label">Active</span></div>
        <div class="stat"><span class="value">{{ d.slaComplianceRate }}%</span><span class="label">SLA compliance</span></div>
        <div class="stat"><span class="value">{{ d.slaBreaches }}</span><span class="label">SLA breaches</span></div>
        <div class="stat"><span class="value">{{ d.averageResolutionHours }}h</span><span class="label">Avg resolution time</span></div>
        <div class="stat"><span class="value">{{ d.averageQaScore }}%</span><span class="label">Avg QA score</span></div>
        <div class="stat"><span class="value">{{ d.ticketsAwaitingQa }}</span><span class="label">Awaiting QA</span></div>
      </div>

      <div class="card">
        <h2>Tickets by status</h2>
        @for (s of statuses; track s) {
          <div class="bar-row">
            <span class="bar-label">{{ s }}</span>
            <div class="bar-track">
              <div class="bar status-{{ s }}" [style.width.%]="percent(d.ticketsByStatus[s], d.totalTickets)"></div>
            </div>
            <span class="bar-value">{{ d.ticketsByStatus[s] }}</span>
          </div>
        }
      </div>

      <div class="card">
        <h2>Agent workload</h2>
        <table>
          <thead><tr><th>Agent</th><th>Total</th><th>Active</th><th>SLA breaches</th></tr></thead>
          <tbody>
            @for (a of d.agents; track a.agentName) {
              <tr><td>{{ a.agentName }}</td><td>{{ a.totalTickets }}</td><td>{{ a.activeTickets }}</td><td>{{ a.slaBreaches }}</td></tr>
            } @empty {
              <tr><td colspan="4" class="muted">No assigned tickets yet.</td></tr>
            }
          </tbody>
        </table>
      </div>
    }
  `,
})
export class DashboardComponent implements OnInit {
  private readonly api = inject(ApiService);

  readonly statuses = STATUSES;
  readonly data = signal<Dashboard | null>(null);
  readonly error = signal('');

  ngOnInit(): void {
    this.api.getDashboard().subscribe({
      next: (d) => this.data.set(d),
      error: (err) => this.error.set(errorMessage(err)),
    });
  }

  percent(value: number, total: number): number {
    return total === 0 ? 0 : (value / total) * 100;
  }
}
