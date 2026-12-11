package com.hemanth.helpdesk.service;

import com.hemanth.helpdesk.dto.QaReviewRequest;
import com.hemanth.helpdesk.dto.QaReviewResponse;
import com.hemanth.helpdesk.dto.TicketResponse;
import com.hemanth.helpdesk.entity.QaReview;
import com.hemanth.helpdesk.entity.Ticket;
import com.hemanth.helpdesk.entity.User;
import com.hemanth.helpdesk.event.TicketNotificationEvent;
import com.hemanth.helpdesk.exception.BusinessRuleException;
import com.hemanth.helpdesk.repository.QaReviewRepository;
import com.hemanth.helpdesk.repository.TicketRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/** QA audits: one review per resolved or closed ticket, scored against a five-point checklist. */
@Service
public class QaReviewService {

    private final QaReviewRepository reviewRepository;
    private final TicketRepository ticketRepository;
    private final TicketService ticketService;
    private final UserService userService;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public QaReviewService(QaReviewRepository reviewRepository, TicketRepository ticketRepository,
                           TicketService ticketService, UserService userService,
                           ApplicationEventPublisher events, Clock clock) {
        this.reviewRepository = reviewRepository;
        this.ticketRepository = ticketRepository;
        this.ticketService = ticketService;
        this.userService = userService;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public QaReviewResponse review(Long ticketId, QaReviewRequest request, String reviewerEmail) {
        Ticket ticket = ticketService.findTicket(ticketId);
        if (!TicketService.FINISHED.contains(ticket.getStatus())) {
            throw new BusinessRuleException("Only resolved or closed tickets can be reviewed. Ticket #" + ticketId
                    + " is " + ticket.getStatus());
        }
        if (reviewRepository.existsByTicket_Id(ticketId)) {
            throw new BusinessRuleException("Ticket #" + ticketId + " has already been reviewed");
        }
        User reviewer = userService.getByEmail(reviewerEmail);
        QaReview review = reviewRepository.save(new QaReview(ticket, reviewer,
                request.acknowledgedPromptly(), request.identifiedRootCause(), request.resolvedCorrectly(),
                request.followedProcess(), request.professionalTone(), request.remarks(),
                LocalDateTime.now(clock)));

        if (ticket.getAssignedAgent() != null) {
            events.publishEvent(new TicketNotificationEvent(ticketId, ticket.getAssignedAgent().getEmail(),
                    "QA review for ticket #" + ticketId + ": score " + review.getScore() + "%"));
        }
        return QaReviewResponse.from(review);
    }

    @Transactional(readOnly = true)
    public List<QaReviewResponse> allReviews() {
        return reviewRepository.findAllByOrderByCreatedAtDesc().stream().map(QaReviewResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> awaitingReview() {
        LocalDateTime now = LocalDateTime.now(clock);
        return ticketRepository.findAwaitingQaReview(TicketService.FINISHED).stream()
                .map(t -> TicketResponse.from(t, now))
                .toList();
    }
}
