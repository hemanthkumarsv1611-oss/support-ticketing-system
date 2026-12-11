package com.hemanth.helpdesk.entity;

import com.hemanth.helpdesk.exception.InvalidStatusTransitionException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.LocalDateTime;

@Entity
@Table(name = "tickets")
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(nullable = false)
    private String category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketStatus status = TicketStatus.OPEN;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id")
    private User customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agent_id")
    private User assignedAgent;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    /** Deadline worked out from the priority's SLA when the ticket is created. */
    @Column(nullable = false)
    private LocalDateTime slaDueAt;

    private LocalDateTime resolvedAt;

    @Column(nullable = false)
    private boolean slaBreached;

    /**
     * Optimistic locking: Hibernate increases this number on every update and refuses to save
     * a ticket that someone else changed in the meantime (two agents editing at once).
     */
    @Version
    private Long version;

    protected Ticket() {
    }

    public Ticket(String title, String description, String category, Priority priority, User customer,
                  LocalDateTime now) {
        this.title = title;
        this.description = description;
        this.category = category;
        this.priority = priority;
        this.customer = customer;
        this.createdAt = now;
        this.updatedAt = now;
        this.slaDueAt = now.plus(priority.getSla());
    }

    /** Moves the ticket to a new status, enforcing the lifecycle rules in TicketStatus. */
    public void changeStatus(TicketStatus next, LocalDateTime now) {
        if (!status.canMoveTo(next)) {
            throw new InvalidStatusTransitionException(status, next);
        }
        if (next == TicketStatus.RESOLVED) {
            resolvedAt = now;
            if (now.isAfter(slaDueAt)) {
                slaBreached = true;
            }
        }
        if (next == TicketStatus.IN_PROGRESS && status == TicketStatus.RESOLVED) {
            resolvedAt = null; // reopened
        }
        status = next;
        updatedAt = now;
    }

    public void assignTo(User agent) {
        this.assignedAgent = agent;
    }

    /** True if the ticket is still being worked on and its SLA deadline has passed. */
    public boolean isOverdue(LocalDateTime now) {
        return status.isActive() && now.isAfter(slaDueAt);
    }

    public void markSlaBreached(LocalDateTime now) {
        this.slaBreached = true;
        this.updatedAt = now;
    }

    public boolean isCustomer(String email) {
        return customer.getEmail().equals(email);
    }

    public boolean isAssignedTo(String email) {
        return assignedAgent != null && assignedAgent.getEmail().equals(email);
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getCategory() {
        return category;
    }

    public Priority getPriority() {
        return priority;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public User getCustomer() {
        return customer;
    }

    public User getAssignedAgent() {
        return assignedAgent;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public LocalDateTime getSlaDueAt() {
        return slaDueAt;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public boolean isSlaBreached() {
        return slaBreached;
    }

    public Long getVersion() {
        return version;
    }
}
