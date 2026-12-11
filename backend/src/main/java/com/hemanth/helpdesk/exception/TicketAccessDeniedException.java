package com.hemanth.helpdesk.exception;

import org.springframework.http.HttpStatus;

public class TicketAccessDeniedException extends ApiException {

    public TicketAccessDeniedException(String message) {
        super(message, HttpStatus.FORBIDDEN);
    }
}
