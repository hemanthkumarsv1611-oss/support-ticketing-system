package com.hemanth.helpdesk.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * A quality audit of one resolved ticket, scored against a five-point checklist,
 * the same way QA analysts audit calls, chats and emails in a support centre.
 */
@Entity
@Table(name = "qa_reviews")
public class QaReview {

    public static final int CHECKLIST_SIZE = 5;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", unique = true)
    private Ticket ticket;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reviewer_id")
    private User reviewer;

    private boolean acknowledgedPromptly;
    private boolean identifiedRootCause;
    private boolean resolvedCorrectly;
    private boolean followedProcess;
    private boolean professionalTone;

    /** Percentage of checklist points met, 0 to 100. */
    @Column(nullable = false)
    private int score;

    @Column(length = 1000)
    private String remarks;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    protected QaReview() {
    }

    public QaReview(Ticket ticket, User reviewer, boolean acknowledgedPromptly, boolean identifiedRootCause,
                    boolean resolvedCorrectly, boolean followedProcess, boolean professionalTone,
                    String remarks, LocalDateTime createdAt) {
        this.ticket = ticket;
        this.reviewer = reviewer;
        this.acknowledgedPromptly = acknowledgedPromptly;
        this.identifiedRootCause = identifiedRootCause;
        this.resolvedCorrectly = resolvedCorrectly;
        this.followedProcess = followedProcess;
        this.professionalTone = professionalTone;
        this.remarks = remarks;
        this.createdAt = createdAt;
        this.score = calculateScore();
    }

    private int calculateScore() {
        int passed = 0;
        for (boolean point : new boolean[]{acknowledgedPromptly, identifiedRootCause, resolvedCorrectly,
                followedProcess, professionalTone}) {
            if (point) {
                passed++;
            }
        }
        return passed * 100 / CHECKLIST_SIZE;
    }

    public Long getId() {
        return id;
    }

    public Ticket getTicket() {
        return ticket;
    }

    public User getReviewer() {
        return reviewer;
    }

    public boolean isAcknowledgedPromptly() {
        return acknowledgedPromptly;
    }

    public boolean isIdentifiedRootCause() {
        return identifiedRootCause;
    }

    public boolean isResolvedCorrectly() {
        return resolvedCorrectly;
    }

    public boolean isFollowedProcess() {
        return followedProcess;
    }

    public boolean isProfessionalTone() {
        return professionalTone;
    }

    public int getScore() {
        return score;
    }

    public String getRemarks() {
        return remarks;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
