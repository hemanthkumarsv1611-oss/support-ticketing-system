package com.hemanth.helpdesk.dto;

import com.hemanth.helpdesk.entity.QaReview;

import java.time.LocalDateTime;

public record QaReviewResponse(
        Long id,
        Long ticketId,
        String ticketTitle,
        String agentName,
        String reviewerName,
        boolean acknowledgedPromptly,
        boolean identifiedRootCause,
        boolean resolvedCorrectly,
        boolean followedProcess,
        boolean professionalTone,
        int score,
        String remarks,
        LocalDateTime createdAt) {

    public static QaReviewResponse from(QaReview r) {
        var ticket = r.getTicket();
        return new QaReviewResponse(r.getId(), ticket.getId(), ticket.getTitle(),
                ticket.getAssignedAgent() == null ? null : ticket.getAssignedAgent().getName(),
                r.getReviewer().getName(),
                r.isAcknowledgedPromptly(), r.isIdentifiedRootCause(), r.isResolvedCorrectly(),
                r.isFollowedProcess(), r.isProfessionalTone(), r.getScore(), r.getRemarks(), r.getCreatedAt());
    }
}
