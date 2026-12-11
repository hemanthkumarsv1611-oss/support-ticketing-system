import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { User } from '../models';

interface StoredAuth {
  token: string;
  user: User;
}

/**
 * Keeps track of who is logged in. The backend uses HTTP Basic auth, so "logging in" means
 * checking the email and password against /api/auth/me and remembering them (base64) for
 * later requests. The current user is a signal, so the UI updates automatically.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly storageKey = 'helpdesk.auth';

  private readonly stored = signal<StoredAuth | null>(this.load());

  readonly user = computed(() => this.stored()?.user ?? null);
  readonly isLoggedIn = computed(() => this.stored() !== null);
  readonly token = computed(() => this.stored()?.token ?? null);

  login(email: string, password: string): Observable<User> {
    const token = btoa(`${email.trim().toLowerCase()}:${password}`);
    return this.http
      .get<User>('/api/auth/me', { headers: { Authorization: `Basic ${token}` } })
      .pipe(
        tap((user) => {
          const auth = { token, user };
          localStorage.setItem(this.storageKey, JSON.stringify(auth));
          this.stored.set(auth);
        }),
      );
  }

  register(name: string, email: string, password: string): Observable<User> {
    return this.http.post<User>('/api/auth/register', { name, email, password });
  }

  logout(): void {
    localStorage.removeItem(this.storageKey);
    this.stored.set(null);
  }

  hasRole(...roles: string[]): boolean {
    const user = this.user();
    return user !== null && roles.includes(user.role);
  }

  private load(): StoredAuth | null {
    try {
      const raw = localStorage.getItem(this.storageKey);
      return raw ? (JSON.parse(raw) as StoredAuth) : null;
    } catch {
      return null;
    }
  }
}
