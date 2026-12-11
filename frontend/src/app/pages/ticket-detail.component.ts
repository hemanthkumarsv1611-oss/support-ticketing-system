import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { QaReview, Ticket, TicketComment, TicketStatus, errorMessage } from '../models';
import { ApiService } from '../services/api.service';
import { AuthService } from '../services/auth.service';

@Component({
  selector: 'app-ticket-detail',
  standalone: true,
  imports: [DatePipe, FormsModule, ReactiveFormsModule, RouterLink],
  template: `
    <a routerLink="/tickets">&larr; Back to tickets</a>

    @if (error()) { <p class="error">{{ error() }}</p> }

    @if (ticket(); as t) {
      <div class="card">
        <div class="page-header">
          <h1>#{{ t.id }} {{ t.title }}</h1>
          <span class="badge status-{{ t.status }}">{{ t.status }}</span>
        </div>
        <p>{{ t.description }}</p>
        <div class="facts">
          <div><strong>Priority</strong><span class="badge priority-{{ t.priority }}">{{ t.priority }}</span></div>
          <div><strong>Category</strong>{{ t.category }}</div>
          <div><strong>Customer</strong>{{ t.customerName }}</div>
          <div><strong>Agent</strong>{{ t.agentName ?? 'Unassigned' }}</div>
          <div><strong>Created</strong>{{ t.createdAt | date: 'dd MMM yyyy, HH:mm' }}</div>
          <div>
            <strong>SLA due</strong>{{ t.slaDueAt | date: 'dd MMM yyyy, HH:mm' }}
            @if (t.slaBreached) { <span class="badge breach">breached</span> }
            @else if (t.overdue) { <span class="badge breach">overdue</span> }
          </div>
          @if (t.resolvedAt) {
            <div><strong>Resolved</strong>{{ t.resolvedAt | date: 'dd MMM yyyy, HH:mm' }}</div>
          }
        </div>

        @if (actions().length > 0) {
          <div class="status-actions">
            <input [(ngModel)]="statusNote" placeholder="Optional note for this change" />
            @for (next of actions(); track next) {
              <button type="button" (click)="changeStatus(next)" [disabled]="busy()">{{ actionLabel(next) }}</button>
            }
          </div>
        }
      </div>

      @if (canReview()) {
        <div class="card">
          <h2>QA review</h2>
          @if (review(); as r) {
            <p class="success">Review saved. Score: <strong>{{ r.score }}%</strong></p>
          } @else {
            <form [formGroup]="qaForm" (ngSubmit)="submitReview()">
              <label class="check"><input type="checkbox" formControlName="acknowledgedPromptly" /> Acknowledged the customer promptly</label>
              <label class="check"><input type="checkbox" formControlName="identifiedRootCause" /> Identified the root cause</label>
              <label class="check"><input type="checkbox" formControlName="resolvedCorrectly" /> Resolved the issue correctly</label>
              <label class="check"><input type="checkbox" formControlName="followedProcess" /> Followed the process and guidelines</label>
              <label class="check"><input type="checkbox" formControlName="professionalTone" /> Professional, clear communication</label>
              <label>Remarks <textarea formControlName="remarks" rows="3"></textarea></label>
              <button type="submit" [disabled]="busy()">Submit review</button>
            </form>
          }
        </div>
      }

      <div class="card">
        <h2>Conversation and history</h2>
        @for (c of comments(); track c.id) {
          <div class="comment" [class.from-agent]="c.authorRole === 'AGENT'">
            <div class="meta">{{ c.authorName }} ({{ c.authorRole }}) &middot; {{ c.createdAt | date: 'dd MMM, HH:mm' }}</div>
            <div>{{ c.message }}</div>
          </div>
        } @empty {
          <p class="muted">No messages yet.</p>
        }

        @if (!auth.hasRole('QA') && t.status !== 'CLOSED') {
          <div class="reply">
            <textarea [(ngModel)]="newComment" rows="3" placeholder="Write a reply"></textarea>
            <button type="button" (click)="addComment()" [disabled]="!newComment.trim() || busy()">Send</button>
          </div>
        }
      </div>
    }
  `,
})
export class TicketDetailComponent implements OnInit {
  /** Filled from the :id route parameter (withComponentInputBinding). */
  readonly id = input.required<string>();

  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);
  readonly auth = inject(AuthService);

  readonly ticket = signal<Ticket | null>(null);
  readonly comments = signal<TicketComment[]>([]);
  readonly review = signal<QaReview | null>(null);
  readonly error = signal('');
  readonly busy = signal(false);
  statusNote = '';
  newComment = '';

  readonly qaForm = this.fb.nonNullable.group({
    acknowledgedPromptly: false,
    identifiedRootCause: false,
    resolvedCorrectly: false,
    followedProcess: false,
    professionalTone: false,
    remarks: '',
  });

  /** Which status buttons this user gets, mirroring the backend rules. */
  readonly actions = computed<TicketStatus[]>(() => {
    const t = this.ticket();
    const role = this.auth.user()?.role;
    if (!t || role === 'QA') {
      return [];
    }
    if (role === 'CUSTOMER') {
      return t.status === 'RESOLVED' ? ['CLOSED', 'IN_PROGRESS'] : [];
    }
    return t.allowedNextStatuses;
  });

  readonly canReview = computed(() => {
    const t = this.ticket();
    return this.auth.hasRole('QA') && !!t && (t.status === 'RESOLVED' || t.status === 'CLOSED');
  });

  ngOnInit(): void {
    this.load();
  }

  actionLabel(status: TicketStatus): string {
    const current = this.ticket()?.status;
    if (status === 'IN_PROGRESS') {
      return current === 'RESOLVED' ? 'Reopen' : 'Start work';
    }
    return { OPEN: 'Open', ESCALATED: 'Escalate', RESOLVED: 'Mark resolved', CLOSED: 'Close ticket' }[status];
  }

  changeStatus(status: TicketStatus): void {
    this.run(this.api.changeStatus(this.ticketId(), status, this.statusNote), (t) => {
      this.ticket.set(t);
      this.statusNote = '';
      this.loadComments();
    });
  }

  addComment(): void {
    this.run(this.api.addComment(this.ticketId(), this.newComment.trim()), () => {
      this.newComment = '';
      this.loadComments();
    });
  }

  submitReview(): void {
    this.run(this.api.submitQaReview(this.ticketId(), this.qaForm.getRawValue()), (r) => this.review.set(r));
  }

  private ticketId(): number {
    return Number(this.id());
  }

  private load(): void {
    this.api.getTicket(this.ticketId()).subscribe({
      next: (t) => this.ticket.set(t),
      error: (err) => this.error.set(errorMessage(err)),
    });
    this.loadComments();
  }

  private loadComments(): void {
    this.api.getComments(this.ticketId()).subscribe({
      next: (c) => this.comments.set(c),
      error: () => this.comments.set([]),
    });
  }

  /** Runs a request with a busy flag and shows the backend's error message if it fails. */
  private run<T>(request: import('rxjs').Observable<T>, onSuccess: (value: T) => void): void {
    this.busy.set(true);
    this.error.set('');
    request.subscribe({
      next: (value) => {
        this.busy.set(false);
        onSuccess(value);
      },
      error: (err) => {
        this.busy.set(false);
        this.error.set(errorMessage(err));
      },
    });
  }
}
