// Types that mirror the backend's JSON responses.

export type Role = 'CUSTOMER' | 'AGENT' | 'QA';
export type TicketStatus = 'OPEN' | 'IN_PROGRESS' | 'ESCALATED' | 'RESOLVED' | 'CLOSED';
export type Priority = 'URGENT' | 'HIGH' | 'MEDIUM' | 'LOW';

export const STATUSES: TicketStatus[] = ['OPEN', 'IN_PROGRESS', 'ESCALATED', 'RESOLVED', 'CLOSED'];
export const PRIORITIES: Priority[] = ['URGENT', 'HIGH', 'MEDIUM', 'LOW'];

export interface User {
  id: number;
  name: string;
  email: string;
  role: Role;
}

export interface Ticket {
  id: number;
  title: string;
  description: string;
  category: string;
  priority: Priority;
  status: TicketStatus;
  allowedNextStatuses: TicketStatus[];
  customerName: string;
  agentName: string | null;
  agentEmail: string | null;
  createdAt: string;
  updatedAt: string;
  slaDueAt: string;
  resolvedAt: string | null;
  slaBreached: boolean;
  overdue: boolean;
}

export interface TicketComment {
  id: number;
  authorName: string;
  authorRole: Role;
  message: string;
  createdAt: string;
}

export interface NewTicket {
  title: string;
  description: string;
  category: string;
  priority: Priority;
}

export interface QaChecklist {
  acknowledgedPromptly: boolean;
  identifiedRootCause: boolean;
  resolvedCorrectly: boolean;
  followedProcess: boolean;
  professionalTone: boolean;
  remarks: string;
}

export interface QaReview extends QaChecklist {
  id: number;
  ticketId: number;
  ticketTitle: string;
  agentName: string | null;
  reviewerName: string;
  score: number;
  createdAt: string;
}

export interface AgentWorkload {
  agentName: string;
  totalTickets: number;
  activeTickets: number;
  slaBreaches: number;
}

export interface Dashboard {
  totalTickets: number;
  activeTickets: number;
  ticketsByStatus: Record<TicketStatus, number>;
  slaBreaches: number;
  slaComplianceRate: number;
  averageResolutionHours: number;
  averageQaScore: number;
  ticketsAwaitingQa: number;
  agents: AgentWorkload[];
}

export interface AppNotification {
  id: number;
  message: string;
  ticketId: number | null;
  createdAt: string;
}

/** Pulls the backend's error message out of an HTTP error, with a fallback. */
export function errorMessage(err: unknown): string {
  const anyErr = err as { error?: { message?: string }; status?: number };
  if (anyErr?.error?.message) {
    return anyErr.error.message;
  }
  if (anyErr?.status === 0) {
    return 'Cannot reach the server. Is the backend running on port 8080?';
  }
  return 'Something went wrong. Please try again.';
}
