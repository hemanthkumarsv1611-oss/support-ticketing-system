import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  AppNotification,
  Dashboard,
  NewTicket,
  QaChecklist,
  QaReview,
  Ticket,
  TicketComment,
  TicketStatus,
} from '../models';

/** All calls to the helpdesk backend. The auth header is added by authInterceptor. */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly base = '/api';

  getTickets(status?: TicketStatus | ''): Observable<Ticket[]> {
    let params = new HttpParams();
    if (status) {
      params = params.set('status', status);
    }
    return this.http.get<Ticket[]>(`${this.base}/tickets`, { params });
  }

  getTicket(id: number): Observable<Ticket> {
    return this.http.get<Ticket>(`${this.base}/tickets/${id}`);
  }

  createTicket(ticket: NewTicket): Observable<Ticket> {
    return this.http.post<Ticket>(`${this.base}/tickets`, ticket);
  }

  changeStatus(id: number, status: TicketStatus, note: string): Observable<Ticket> {
    return this.http.patch<Ticket>(`${this.base}/tickets/${id}/status`, { status, note });
  }

  getComments(id: number): Observable<TicketComment[]> {
    return this.http.get<TicketComment[]>(`${this.base}/tickets/${id}/comments`);
  }

  addComment(id: number, message: string): Observable<TicketComment> {
    return this.http.post<TicketComment>(`${this.base}/tickets/${id}/comments`, { message });
  }

  submitQaReview(id: number, checklist: QaChecklist): Observable<QaReview> {
    return this.http.post<QaReview>(`${this.base}/tickets/${id}/qa-review`, checklist);
  }

  getPendingQa(): Observable<Ticket[]> {
    return this.http.get<Ticket[]>(`${this.base}/qa/pending`);
  }

  getQaReviews(): Observable<QaReview[]> {
    return this.http.get<QaReview[]>(`${this.base}/qa/reviews`);
  }

  getDashboard(): Observable<Dashboard> {
    return this.http.get<Dashboard>(`${this.base}/dashboard`);
  }

  getNotifications(): Observable<AppNotification[]> {
    return this.http.get<AppNotification[]>(`${this.base}/notifications`);
  }
}
