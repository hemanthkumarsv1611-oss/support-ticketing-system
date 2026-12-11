package com.hemanth.helpdesk.service;

import com.hemanth.helpdesk.entity.Priority;
import com.hemanth.helpdesk.entity.Role;
import com.hemanth.helpdesk.entity.Ticket;
import com.hemanth.helpdesk.entity.TicketStatus;
import com.hemanth.helpdesk.entity.User;
import com.hemanth.helpdesk.event.TicketNotificationEvent;
import com.hemanth.helpdesk.repository.TicketRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SlaMonitorServiceTest {

    private static final LocalDateTime T0 = LocalDateTime.of(2026, 1, 10, 9, 0);

    @Mock
    private TicketRepository ticketRepository;
    @Mock
    private ApplicationEventPublisher events;

    @Test
    void overdueTicketsAreFlaggedEscalatedAndNotified() {
        User customer = new User("Ravi", "ravi@x.com", "pw", Role.CUSTOMER);
        User agent = new User("Anita", "anita@x.com", "pw", Role.AGENT);
        Ticket ticket = new Ticket("Charged twice", "Two debits", "Billing", Priority.URGENT, customer, T0);
        ticket.assignTo(agent);
        ticket.changeStatus(TicketStatus.IN_PROGRESS, T0.plusMinutes(30));

        LocalDateTime now = T0.plusHours(5); // URGENT SLA is 4 hours
        when(ticketRepository.findByStatusInAndSlaDueAtBeforeAndSlaBreachedFalse(any(), eq(now)))
                .thenReturn(List.of(ticket));

        SlaMonitorService monitor = new SlaMonitorService(ticketRepository, events, Clock.systemDefaultZone());
        int flagged = monitor.checkSlaBreaches(now);

        assertThat(flagged).isEqualTo(1);
        assertThat(ticket.isSlaBreached()).isTrue();
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.ESCALATED);
        verify(events, times(2)).publishEvent(any(TicketNotificationEvent.class)); // agent + customer
    }
}
