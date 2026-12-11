package com.hemanth.helpdesk.entity;

import java.time.Duration;

/**
 * Each priority carries its own SLA: how long the support team has to resolve the ticket.
 */
public enum Priority {
    URGENT(Duration.ofHours(4)),
    HIGH(Duration.ofHours(8)),
    MEDIUM(Duration.ofHours(24)),
    LOW(Duration.ofHours(72));

    private final Duration sla;

    Priority(Duration sla) {
        this.sla = sla;
    }

    public Duration getSla() {
        return sla;
    }
}
