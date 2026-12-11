package com.hemanth.helpdesk.entity;

import java.util.EnumSet;
import java.util.Set;

/**
 * Ticket lifecycle as a small state machine. Each status lists the statuses it may move to,
 * so an invalid jump (for example OPEN straight to CLOSED) is refused in one place.
 *
 *   OPEN -> IN_PROGRESS -> RESOLVED -> CLOSED
 *     \         |    ^        |
 *      \        v    |        v
 *       --> ESCALATED      IN_PROGRESS (reopened)
 */
public enum TicketStatus {
    OPEN,
    IN_PROGRESS,
    ESCALATED,
    RESOLVED,
    CLOSED;

    public Set<TicketStatus> allowedNext() {
        return switch (this) {
            case OPEN -> EnumSet.of(IN_PROGRESS, ESCALATED);
            case IN_PROGRESS -> EnumSet.of(ESCALATED, RESOLVED);
            case ESCALATED -> EnumSet.of(IN_PROGRESS, RESOLVED);
            case RESOLVED -> EnumSet.of(CLOSED, IN_PROGRESS);
            case CLOSED -> EnumSet.noneOf(TicketStatus.class);
        };
    }

    public boolean canMoveTo(TicketStatus next) {
        return allowedNext().contains(next);
    }

    /** Tickets the support team still has to work on, which count towards SLA and workload. */
    public boolean isActive() {
        return this == OPEN || this == IN_PROGRESS || this == ESCALATED;
    }
}
