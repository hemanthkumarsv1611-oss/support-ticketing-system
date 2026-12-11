package com.hemanth.helpdesk.dto;

import com.hemanth.helpdesk.entity.Priority;
import com.hemanth.helpdesk.entity.Ticket;
import com.hemanth.helpdesk.entity.TicketStatus;

import java.time.LocalDateTime;
import java.util.Set;

public record TicketResponse(
        Long id,
        String title,
        String description,
        String category,
        Priority priority,
        TicketStatus status,
        Set<TicketStatus> allowedNextStatuses,
        String customerName,
        String agentName,
        String agentEmail,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime slaDueAt,
        LocalDateTime resolvedAt,
        boolean slaBreached,
        boolean overdue) {

    public static TicketResponse from(Ticket t, LocalDateTime now) {
        return new TicketResponse(
                t.getId(), t.getTitle(), t.getDescription(), t.getCategory(), t.getPriority(), t.getStatus(),
                t.getStatus().allowedNext(),
                t.getCustomer().getName(),
                t.getAssignedAgent() == null ? null : t.getAssignedAgent().getName(),
                t.getAssignedAgent() == null ? null : t.getAssignedAgent().getEmail(),
                t.getCreatedAt(), t.getUpdatedAt(), t.getSlaDueAt(), t.getResolvedAt(),
                t.isSlaBreached(), t.isOverdue(now));
    }
}
