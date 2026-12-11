package com.hemanth.helpdesk.dto;

import com.hemanth.helpdesk.entity.TicketStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** New status plus an optional note, which is saved as a comment on the ticket. */
public record StatusChangeRequest(@NotNull TicketStatus status, @Size(max = 2000) String note) {
}
