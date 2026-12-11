import { Routes } from '@angular/router';
import { authGuard, roleGuard } from './auth.guards';
import { DashboardComponent } from './pages/dashboard.component';
import { LoginComponent } from './pages/login.component';
import { NotificationsComponent } from './pages/notifications.component';
import { QaComponent } from './pages/qa.component';
import { RegisterComponent } from './pages/register.component';
import { TicketDetailComponent } from './pages/ticket-detail.component';
import { TicketListComponent } from './pages/ticket-list.component';
import { TicketNewComponent } from './pages/ticket-new.component';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'tickets' },
  { path: 'login', component: LoginComponent },
  { path: 'register', component: RegisterComponent },
  { path: 'tickets', component: TicketListComponent, canActivate: [authGuard] },
  { path: 'tickets/new', component: TicketNewComponent, canActivate: [roleGuard('CUSTOMER')] },
  { path: 'tickets/:id', component: TicketDetailComponent, canActivate: [authGuard] },
  { path: 'qa', component: QaComponent, canActivate: [roleGuard('QA')] },
  { path: 'dashboard', component: DashboardComponent, canActivate: [roleGuard('AGENT', 'QA')] },
  { path: 'notifications', component: NotificationsComponent, canActivate: [authGuard] },
  { path: '**', redirectTo: 'tickets' },
];
