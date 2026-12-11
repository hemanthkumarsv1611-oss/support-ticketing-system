package com.hemanth.helpdesk.dto;

import com.hemanth.helpdesk.entity.Notification;

import java.time.LocalDateTime;

public record NotificationResponse(Long id, String message, Long ticketId, LocalDateTime createdAt) {

    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.getId(), n.getMessage(), n.getTicketId(), n.getCreatedAt());
    }
}
