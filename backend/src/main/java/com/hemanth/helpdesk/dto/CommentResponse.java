package com.hemanth.helpdesk.dto;

import com.hemanth.helpdesk.entity.Role;
import com.hemanth.helpdesk.entity.TicketComment;

import java.time.LocalDateTime;

public record CommentResponse(Long id, String authorName, Role authorRole, String message, LocalDateTime createdAt) {

    public static CommentResponse from(TicketComment c) {
        return new CommentResponse(c.getId(), c.getAuthor().getName(), c.getAuthor().getRole(), c.getMessage(),
                c.getCreatedAt());
    }
}
