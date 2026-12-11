package com.hemanth.helpdesk.entity;

import com.hemanth.helpdesk.exception.InvalidStatusTransitionException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Plain unit tests of the domain rules, no Spring needed. */
class TicketLifecycleTest {

    private static final LocalDateTime T0 = LocalDateTime.of(2026, 1, 10, 9, 0);

    private Ticket newTicket(Priority priority) {
        User customer = new User("Ravi", "ravi@x.com", "pw", Role.CUSTOMER);
        return new Ticket("Login issue", "Cannot log in", "Login", priority, customer, T0);
    }

    @ParameterizedTest
    @CsvSource({
            "OPEN, IN_PROGRESS, true",
            "OPEN, ESCALATED, true",
            "OPEN, CLOSED, false",
            "OPEN, RESOLVED, false",
            "IN_PROGRESS, RESOLVED, true",
            "ESCALATED, IN_PROGRESS, true",
            "RESOLVED, CLOSED, true",
            "RESOLVED, IN_PROGRESS, true",
            "CLOSED, IN_PROGRESS, false"
    })
    void statusTransitions(TicketStatus from, TicketStatus to, boolean allowed) {
        assertThat(from.canMoveTo(to)).isEqualTo(allowed);
    }

    @Test
    void slaDeadlineDependsOnPriority() {
        assertThat(newTicket(Priority.URGENT).getSlaDueAt()).isEqualTo(T0.plusHours(4));
        assertThat(newTicket(Priority.LOW).getSlaDueAt()).isEqualTo(T0.plusHours(72));
    }

    @Test
    void invalidTransitionIsRefused() {
        Ticket ticket = newTicket(Priority.HIGH);
        assertThatThrownBy(() -> ticket.changeStatus(TicketStatus.CLOSED, T0.plusHours(1)))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessageContaining("OPEN to CLOSED");
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
    }

    @Test
    void resolvingWithinSlaIsNotABreach() {
        Ticket ticket = newTicket(Priority.HIGH); // 8 hour SLA
        ticket.changeStatus(TicketStatus.IN_PROGRESS, T0.plusHours(1));
        ticket.changeStatus(TicketStatus.RESOLVED, T0.plusHours(6));

        assertThat(ticket.isSlaBreached()).isFalse();
        assertThat(ticket.getResolvedAt()).isEqualTo(T0.plusHours(6));
    }

    @Test
    void resolvingAfterDeadlineIsABreach() {
        Ticket ticket = newTicket(Priority.URGENT); // 4 hour SLA
        ticket.changeStatus(TicketStatus.IN_PROGRESS, T0.plusHours(1));
        ticket.changeStatus(TicketStatus.RESOLVED, T0.plusHours(5));

        assertThat(ticket.isSlaBreached()).isTrue();
    }

    @Test
    void reopeningClearsResolvedTime() {
        Ticket ticket = newTicket(Priority.MEDIUM);
        ticket.changeStatus(TicketStatus.IN_PROGRESS, T0.plusHours(1));
        ticket.changeStatus(TicketStatus.RESOLVED, T0.plusHours(2));
        ticket.changeStatus(TicketStatus.IN_PROGRESS, T0.plusHours(3));

        assertThat(ticket.getResolvedAt()).isNull();
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
    }

    @Test
    void qaScoreIsPercentageOfChecklistMet() {
        Ticket ticket = newTicket(Priority.LOW);
        User qa = new User("QA", "qa@x.com", "pw", Role.QA);

        assertThat(new QaReview(ticket, qa, true, true, true, true, true, null, T0).getScore()).isEqualTo(100);
        assertThat(new QaReview(ticket, qa, true, true, true, true, false, null, T0).getScore()).isEqualTo(80);
        assertThat(new QaReview(ticket, qa, false, false, false, false, false, null, T0).getScore()).isZero();
    }
}
