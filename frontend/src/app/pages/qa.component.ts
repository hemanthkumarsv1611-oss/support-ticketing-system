import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { QaReview, Ticket, errorMessage } from '../models';
import { ApiService } from '../services/api.service';

@Component({
  selector: 'app-qa',
  standalone: true,
  imports: [DatePipe, RouterLink],
  template: `
    <h1>Quality audits</h1>
    @if (error()) { <p class="error">{{ error() }}</p> }

    <div class="card">
      <h2>Waiting for review ({{ pending().length }})</h2>
      @for (t of pending(); track t.id) {
        <div class="row-item">
          <a [routerLink]="['/tickets', t.id]">#{{ t.id }} {{ t.title }}</a>
          <span class="muted">agent: {{ t.agentName }} &middot; resolved {{ t.resolvedAt | date: 'dd MMM, HH:mm' }}</span>
        </div>
      } @empty {
        <p class="muted">Nothing to review right now.</p>
      }
    </div>

    <div class="card">
      <h2>Completed reviews</h2>
      <table>
        <thead><tr><th>Ticket</th><th>Agent</th><th>Score</th><th>Remarks</th><th>Date</th></tr></thead>
        <tbody>
          @for (r of reviews(); track r.id) {
            <tr>
              <td><a [routerLink]="['/tickets', r.ticketId]">#{{ r.ticketId }} {{ r.ticketTitle }}</a></td>
              <td>{{ r.agentName }}</td>
              <td><span class="badge" [class.good]="r.score >= 80" [class.breach]="r.score < 60">{{ r.score }}%</span></td>
              <td>{{ r.remarks }}</td>
              <td>{{ r.createdAt | date: 'dd MMM' }}</td>
            </tr>
          } @empty {
            <tr><td colspan="5" class="muted">No reviews yet.</td></tr>
          }
        </tbody>
      </table>
    </div>
  `,
})
export class QaComponent implements OnInit {
  private readonly api = inject(ApiService);

  readonly pending = signal<Ticket[]>([]);
  readonly reviews = signal<QaReview[]>([]);
  readonly error = signal('');

  ngOnInit(): void {
    this.api.getPendingQa().subscribe({
      next: (p) => this.pending.set(p),
      error: (err) => this.error.set(errorMessage(err)),
    });
    this.api.getQaReviews().subscribe({
      next: (r) => this.reviews.set(r),
      error: (err) => this.error.set(errorMessage(err)),
    });
  }
}
