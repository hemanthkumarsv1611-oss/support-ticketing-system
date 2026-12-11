package com.hemanth.helpdesk.event;

/**
 * Published whenever someone should be told about a ticket (assigned, status changed, escalated,
 * reviewed). The code that changes a ticket does not need to know how notifications are sent.
 */
public record TicketNotificationEvent(Long ticketId, String recipientEmail, String message) {
}
