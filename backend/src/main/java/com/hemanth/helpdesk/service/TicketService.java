package com.hemanth.helpdesk.service;

import com.hemanth.helpdesk.dto.CommentRequest;
import com.hemanth.helpdesk.dto.CommentResponse;
import com.hemanth.helpdesk.dto.CreateTicketRequest;
import com.hemanth.helpdesk.dto.StatusChangeRequest;
import com.hemanth.helpdesk.dto.TicketResponse;
import com.hemanth.helpdesk.entity.Role;
import com.hemanth.helpdesk.entity.Ticket;
import com.hemanth.helpdesk.entity.TicketComment;
import com.hemanth.helpdesk.entity.TicketStatus;
import com.hemanth.helpdesk.entity.User;
import com.hemanth.helpdesk.event.TicketNotificationEvent;
import com.hemanth.helpdesk.exception.NotFoundException;
import com.hemanth.helpdesk.exception.TicketAccessDeniedException;
import com.hemanth.helpdesk.repository.TicketCommentRepository;
import com.hemanth.helpdesk.repository.TicketRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Ticket workflow. Who may see and change a ticket depends on the role:
 * - CUSTOMER: own tickets; may close a resolved ticket or reopen it
 * - AGENT: tickets assigned to them; may move them through the lifecycle
 * - QA: resolved and closed tickets, read only (they audit them through QaReviewService)
 */
@Service
public class TicketService {

    static final Set<TicketStatus> FINISHED = EnumSet.of(TicketStatus.RESOLVED, TicketStatus.CLOSED);

    private final TicketRepository ticketRepository;
    private final TicketCommentRepository commentRepository;
    private final UserService userService;
    private final AssignmentService assignmentService;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public TicketService(TicketRepository ticketRepository, TicketCommentRepository commentRepository,
                         UserService userService, AssignmentService assignmentService,
                         ApplicationEventPublisher events, Clock clock) {
        this.ticketRepository = ticketRepository;
        this.commentRepository = commentRepository;
        this.userService = userService;
        this.assignmentService = assignmentService;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public TicketResponse create(CreateTicketRequest request, String customerEmail) {
        LocalDateTime now = LocalDateTime.now(clock);
        User customer = userService.getByEmail(customerEmail);
        Ticket ticket = new Ticket(request.title(), request.description(), request.category(), request.priority(),
                customer, now);
        assignmentService.pickLeastBusyAgent().ifPresent(ticket::assignTo);
        ticketRepository.save(ticket);

        events.publishEvent(new TicketNotificationEvent(ticket.getId(), customerEmail,
                "We received your ticket #" + ticket.getId() + " (" + ticket.getPriority()
                        + "). Target resolution by " + ticket.getSlaDueAt()));
        if (ticket.getAssignedAgent() != null) {
            events.publishEvent(new TicketNotificationEvent(ticket.getId(), ticket.getAssignedAgent().getEmail(),
                    "New " + ticket.getPriority() + " ticket #" + ticket.getId() + " assigned to you: "
                            + ticket.getTitle()));
        }
        return TicketResponse.from(ticket, now);
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> list(String email, TicketStatus statusFilter) {
        User user = userService.getByEmail(email);
        List<Ticket> tickets = switch (user.getRole()) {
            case CUSTOMER -> ticketRepository.findByCustomer_EmailOrderByCreatedAtDesc(email);
            case AGENT -> ticketRepository.findByAssignedAgent_EmailOrderBySlaDueAtAsc(email);
            case QA -> ticketRepository.findByStatusInOrderByUpdatedAtDesc(FINISHED);
        };
        LocalDateTime now = LocalDateTime.now(clock);
        return tickets.stream()
                .filter(t -> statusFilter == null || t.getStatus() == statusFilter)
                .map(t -> TicketResponse.from(t, now))
                .toList();
    }

    @Transactional(readOnly = true)
    public TicketResponse get(Long id, String email) {
        Ticket ticket = findTicket(id);
        checkCanView(ticket, userService.getByEmail(email));
        return TicketResponse.from(ticket, LocalDateTime.now(clock));
    }

    @Transactional
    public TicketResponse changeStatus(Long id, StatusChangeRequest request, String email) {
        LocalDateTime now = LocalDateTime.now(clock);
        User actor = userService.getByEmail(email);
        Ticket ticket = findTicket(id);
        checkCanView(ticket, actor);

        TicketStatus from = ticket.getStatus();
        TicketStatus to = request.status();
        if (actor.getRole() == Role.QA) {
            throw new TicketAccessDeniedException("QA reviewers cannot change ticket status");
        }
        if (actor.getRole() == Role.CUSTOMER && !(from == TicketStatus.RESOLVED
                && (to == TicketStatus.CLOSED || to == TicketStatus.IN_PROGRESS))) {
            throw new TicketAccessDeniedException("Customers can only close or reopen a resolved ticket");
        }

        ticket.changeStatus(to, now); // enforces the lifecycle rules

        String history = "Status changed from " + from + " to " + to
                + (request.note() == null || request.note().isBlank() ? "" : ". Note: " + request.note());
        commentRepository.save(new TicketComment(ticket, actor, history, now));
        notifyOtherParty(ticket, actor, "Ticket #" + ticket.getId() + " is now " + to);
        return TicketResponse.from(ticket, now);
    }

    @Transactional
    public CommentResponse addComment(Long id, CommentRequest request, String email) {
        LocalDateTime now = LocalDateTime.now(clock);
        User author = userService.getByEmail(email);
        Ticket ticket = findTicket(id);
        checkCanView(ticket, author);
        if (author.getRole() == Role.QA) {
            throw new TicketAccessDeniedException("QA reviewers give feedback through QA reviews");
        }
        TicketComment comment = commentRepository.save(new TicketComment(ticket, author, request.message(), now));
        notifyOtherParty(ticket, author, author.getName() + " replied on ticket #" + ticket.getId());
        return CommentResponse.from(comment);
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> comments(Long id, String email) {
        Ticket ticket = findTicket(id);
        checkCanView(ticket, userService.getByEmail(email));
        return commentRepository.findByTicket_IdOrderByCreatedAtAscIdAsc(id).stream()
                .map(CommentResponse::from)
                .toList();
    }

    Ticket findTicket(Long id) {
        return ticketRepository.findById(id).orElseThrow(() -> new NotFoundException("Ticket not found: " + id));
    }

    private void checkCanView(Ticket ticket, User user) {
        boolean allowed = switch (user.getRole()) {
            case CUSTOMER -> ticket.isCustomer(user.getEmail());
            case AGENT -> ticket.isAssignedTo(user.getEmail());
            case QA -> FINISHED.contains(ticket.getStatus());
        };
        if (!allowed) {
            throw new TicketAccessDeniedException("You do not have access to ticket #" + ticket.getId());
        }
    }

    private void notifyOtherParty(Ticket ticket, User actor, String message) {
        String recipient = actor.getRole() == Role.CUSTOMER
                ? (ticket.getAssignedAgent() == null ? null : ticket.getAssignedAgent().getEmail())
                : ticket.getCustomer().getEmail();
        events.publishEvent(new TicketNotificationEvent(ticket.getId(), recipient, message));
    }
}
