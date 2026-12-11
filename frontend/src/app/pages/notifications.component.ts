import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AppNotification, errorMessage } from '../models';
import { ApiService } from '../services/api.service';

@Component({
  selector: 'app-notifications',
  standalone: true,
  imports: [DatePipe, RouterLink],
  template: `
    <h1>Notifications</h1>
    @if (error()) { <p class="error">{{ error() }}</p> }
    <div class="card">
      @for (n of items(); track n.id) {
        <div class="row-item">
          <span>{{ n.message }}</span>
          <span class="muted">
            {{ n.createdAt | date: 'dd MMM, HH:mm' }}
            @if (n.ticketId) { &middot; <a [routerLink]="['/tickets', n.ticketId]">open ticket</a> }
          </span>
        </div>
      } @empty {
        <p class="muted">No notifications.</p>
      }
    </div>
  `,
})
export class NotificationsComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly items = signal<AppNotification[]>([]);
  readonly error = signal('');

  ngOnInit(): void {
    this.api.getNotifications().subscribe({
      next: (n) => this.items.set(n),
      error: (err) => this.error.set(errorMessage(err)),
    });
  }
}
