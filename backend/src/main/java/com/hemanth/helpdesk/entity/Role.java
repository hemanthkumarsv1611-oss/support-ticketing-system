package com.hemanth.helpdesk.entity;

public enum Role {
    /** Raises tickets and follows them up. */
    CUSTOMER,
    /** Works on tickets assigned to them. */
    AGENT,
    /** Audits resolved tickets against a quality checklist. */
    QA
}
