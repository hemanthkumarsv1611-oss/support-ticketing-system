import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './services/auth.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <header>
      <a routerLink="/" class="brand">HelpDesk</a>
      @if (auth.user(); as user) {
        <nav>
          <a routerLink="/tickets" routerLinkActive="active">Tickets</a>
          @if (auth.hasRole('AGENT', 'QA')) {
            <a routerLink="/dashboard" routerLinkActive="active">Dashboard</a>
          }
          @if (auth.hasRole('QA')) {
            <a routerLink="/qa" routerLinkActive="active">QA audits</a>
          }
          <a routerLink="/notifications" routerLinkActive="active">Notifications</a>
        </nav>
        <div class="user">
          {{ user.name }} <span class="badge">{{ user.role }}</span>
          <button type="button" class="link" (click)="logout()">Log out</button>
        </div>
      }
    </header>
    <main>
      <router-outlet />
    </main>
  `,
})
export class AppComponent {
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  logout(): void {
    this.auth.logout();
    this.router.navigate(['/login']);
  }
}
