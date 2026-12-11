package com.hemanth.helpdesk.service;

import com.hemanth.helpdesk.entity.Ticket;
import com.hemanth.helpdesk.entity.TicketStatus;
import com.hemanth.helpdesk.event.TicketNotificationEvent;
import com.hemanth.helpdesk.repository.TicketRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Background job: finds unfinished tickets that have passed their SLA deadline, flags them as
 * breached and escalates them, then notifies the agent and the customer.
 */
@Service
public class SlaMonitorService {

    private static final Logger log = LoggerFactory.getLogger(SlaMonitorService.class);

    private final TicketRepository ticketRepository;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public SlaMonitorService(TicketRepository ticketRepository, ApplicationEventPublisher events, Clock clock) {
        this.ticketRepository = ticketRepository;
        this.events = events;
        this.clock = clock;
    }

    /**
     * Runs on a fixed delay (default every 60 seconds). It is @Transactional itself because a
     * call from one method to another in the same class bypasses Spring's proxy, so the
     * annotation on checkSlaBreaches alone would not apply here.
     */
    @Scheduled(fixedDelayString = "${helpdesk.sla.check-interval-ms}",
            initialDelayString = "${helpdesk.sla.check-interval-ms}")
    @Transactional
    public void scheduledCheck() {
        int escalated = checkSlaBreaches(LocalDateTime.now(clock));
        if (escalated > 0) {
            log.info("SLA monitor escalated {} ticket(s)", escalated);
        }
    }

    /** Separate from the schedule so tests can pass any "now" they like. Returns the number of tickets flagged. */
    @Transactional
    public int checkSlaBreaches(LocalDateTime now) {
        List<Ticket> overdue = ticketRepository.findByStatusInAndSlaDueAtBeforeAndSlaBreachedFalse(
                AssignmentService.ACTIVE, now);
        for (Ticket ticket : overdue) {
            ticket.markSlaBreached(now);
            if (ticket.getStatus() != TicketStatus.ESCALATED) {
                ticket.changeStatus(TicketStatus.ESCALATED, now);
            }
            String message = "SLA breached on ticket #" + ticket.getId() + " (" + ticket.getPriority()
                    + ", due " + ticket.getSlaDueAt() + "). Ticket escalated.";
            if (ticket.getAssignedAgent() != null) {
                events.publishEvent(new TicketNotificationEvent(ticket.getId(),
                        ticket.getAssignedAgent().getEmail(), message));
            }
            events.publishEvent(new TicketNotificationEvent(ticket.getId(), ticket.getCustomer().getEmail(),
                    "Your ticket #" + ticket.getId() + " has been escalated to make sure it gets resolved quickly."));
        }
        return overdue.size();
    }
}
