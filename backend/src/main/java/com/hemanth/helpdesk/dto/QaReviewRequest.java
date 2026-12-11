package com.hemanth.helpdesk.dto;

import jakarta.validation.constraints.Size;

/** The QA checklist. Each point is met (true) or not (false). */
public record QaReviewRequest(
        boolean acknowledgedPromptly,
        boolean identifiedRootCause,
        boolean resolvedCorrectly,
        boolean followedProcess,
        boolean professionalTone,
        @Size(max = 1000) String remarks) {
}
