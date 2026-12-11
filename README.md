# Customer Support Ticketing System

A full-stack helpdesk built with **Spring Boot (Java 17)** and **Angular 18**.

Support centres run on ticketing tools: customers raise issues, agents resolve them within a service-level agreement (SLA),
and quality analysts audit the finished work. This project is a simplified version of that workflow, built from first-hand
experience of support operations and QA auditing.

## What it does

| Role | Can do |
|---|---|
| **Customer** | Register, raise tickets, reply, close a resolved ticket or reopen it |
| **Agent** | See tickets assigned to them, move them through the lifecycle, reply, view the dashboard |
| **QA reviewer** | Audit resolved tickets against a 5-point checklist, see the dashboard and all reviews |

- **Auto-assignment:** every new ticket goes to the agent with the fewest unfinished tickets
- **SLA per priority:** URGENT 4h, HIGH 8h, MEDIUM 24h, LOW 72h
- **SLA monitor:** a scheduled job flags overdue tickets, escalates them and notifies the agent and customer
- **Ticket lifecycle** enforced as a state machine: `OPEN -> IN_PROGRESS -> RESOLVED -> CLOSED`, with `ESCALATED` and reopening
- **QA audits:** score = percentage of checklist points met; one review per ticket; only resolved or closed tickets
- **Dashboard:** tickets by status, SLA compliance, average resolution time, average QA score, agent workload
- **Notifications** on assignment, replies, status changes, SLA breaches and QA results

## Concepts demonstrated

| Concept | Where to look |
|---|---|
| REST API with layered architecture | `backend/.../controller`, `service`, `repository` |
| Spring Security with HTTP Basic, BCrypt and **role-based method security** (`@PreAuthorize`) | `config/SecurityConfig.java`, controllers |
| Domain logic in the entity: a **state machine** for status changes | `entity/TicketStatus.java`, `entity/Ticket.java` |
| **Optimistic locking** with `@Version` (two agents editing at once) | `entity/Ticket.java`, `OptimisticLockingTest` |
| **Scheduled jobs** with `@Scheduled` | `service/SlaMonitorService.java` |
| Why self-invocation skips `@Transactional`, and how to handle it | comment in `SlaMonitorService.scheduledCheck` |
| **Event-driven design** with `ApplicationEventPublisher` and `@EventListener` | `event/` |
| Testable time with an injected `Clock` | `config/ClockConfig.java` |
| JPQL aggregates, `group by`, `not exists` subquery, constructor expressions | `repository/TicketRepository.java` |
| Bean Validation and a global exception handler | `dto/`, `exception/GlobalExceptionHandler.java` |
| CORS for a separate frontend | `SecurityConfig.corsConfigurationSource` |
| Angular standalone components, **signals**, new control flow (`@if`, `@for`) | `frontend/src/app/pages` |
| Reactive forms with validation | `login`, `register`, `ticket-new`, QA review form |
| HTTP **interceptor** for auth, **route guards** by role | `auth.interceptor.ts`, `auth.guards.ts` |
| Unit tests (JUnit 5, Mockito, parameterized tests) and integration tests (MockMvc) | `backend/src/test` |

## Tech stack

**Backend:** Java 17 · Spring Boot 3.3 · Spring Web · Spring Security · Spring Data JPA (Hibernate) · H2 / MySQL · Maven · JUnit 5 · Mockito
**Frontend:** Angular 18 · TypeScript · RxJS · Reactive Forms

## Run it

**1. Backend** (Java 17+, Maven)

```bash
cd backend
mvn spring-boot:run
```

Runs on http://localhost:8080 with an in-memory H2 database and demo data.

**2. Frontend** (Node 18+)

```bash
cd frontend
npm install
npx ng serve
```

Open http://localhost:4200. API calls are proxied to the backend (`proxy.conf.json`).

### Demo logins (password: `password`)

| Email | Role |
|---|---|
| ravi@customer.com, priya@customer.com | Customer |
| anita@helpdesk.com, vikram@helpdesk.com | Agent |
| qa@helpdesk.com | QA reviewer |

### Optional: MySQL

```bash
docker compose up -d
cd backend && mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

## Tests

```bash
cd backend && mvn test
```

| Test class | What it checks |
|---|---|
| `TicketLifecycleTest` | every allowed and refused status change, SLA deadlines, breach on late resolution, reopening, QA scoring |
| `AssignmentServiceTest` | least-busy agent wins, ties, no agents |
| `SlaMonitorServiceTest` | overdue ticket is flagged, escalated and both parties notified |
| `HelpdeskApiIntegrationTest` | full HTTP flows: auto-assignment, lifecycle and history, invalid transitions (400), role checks (403), auth (401), validation, QA rules (409), SLA escalation, dashboard figures |
| `OptimisticLockingTest` | second of two concurrent edits is rejected, first one is kept |

The frontend is checked with a production build (`npx ng build`), which type-checks every component and template.
GitHub Actions runs both on every push (`.github/workflows/ci.yml`).

## API overview

| Method | Endpoint | Roles |
|---|---|---|
| POST | `/api/auth/register` | public |
| GET | `/api/auth/me` | any |
| POST | `/api/tickets` | customer |
| GET | `/api/tickets?status=OPEN` | any (filtered by role) |
| GET | `/api/tickets/{id}` | participants |
| PATCH | `/api/tickets/{id}/status` | agent, customer (close or reopen) |
| GET, POST | `/api/tickets/{id}/comments` | participants |
| POST | `/api/tickets/{id}/qa-review` | QA |
| GET | `/api/qa/pending`, `/api/qa/reviews` | QA (reviews also agents) |
| GET | `/api/dashboard` | agent, QA |
| GET | `/api/notifications` | any |

## Project structure

```
backend/src/main/java/com/hemanth/helpdesk
├── config/      security, clock, demo data
├── controller/  REST endpoints
├── dto/         request and response records
├── entity/      JPA entities, ticket state machine
├── event/       notification events and listener
├── exception/   custom exceptions and global handler
├── repository/  Spring Data repositories and JPQL queries
└── service/     ticket workflow, assignment, SLA monitor, QA, dashboard

frontend/src/app
├── pages/       login, register, ticket list/new/detail, QA, dashboard, notifications
├── services/    auth (signals) and API client
├── auth.interceptor.ts
└── auth.guards.ts
```
