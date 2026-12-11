package com.hemanth.helpdesk.exception;

import com.hemanth.helpdesk.entity.TicketStatus;
import org.springframework.http.HttpStatus;

public class InvalidStatusTransitionException extends ApiException {

    public InvalidStatusTransitionException(TicketStatus from, TicketStatus to) {
        super("A ticket cannot move from " + from + " to " + to + ". Allowed next: " + from.allowedNext(),
                HttpStatus.BAD_REQUEST);
    }
}
