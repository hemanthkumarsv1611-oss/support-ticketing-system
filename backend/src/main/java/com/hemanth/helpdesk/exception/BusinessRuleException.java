package com.hemanth.helpdesk.exception;

import org.springframework.http.HttpStatus;

/** A request that is well formed but conflicts with the current state (for example a second QA review). */
public class BusinessRuleException extends ApiException {

    public BusinessRuleException(String message) {
        super(message, HttpStatus.CONFLICT);
    }
}
