package com.hemanth.helpdesk.controller;

import com.hemanth.helpdesk.dto.QaReviewRequest;
import com.hemanth.helpdesk.dto.QaReviewResponse;
import com.hemanth.helpdesk.dto.TicketResponse;
import com.hemanth.helpdesk.service.QaReviewService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class QaController {

    private final QaReviewService qaReviewService;

    public QaController(QaReviewService qaReviewService) {
        this.qaReviewService = qaReviewService;
    }

    @PostMapping("/api/tickets/{id}/qa-review")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('QA')")
    public QaReviewResponse review(@PathVariable Long id, @Valid @RequestBody QaReviewRequest request,
                                   Authentication auth) {
        return qaReviewService.review(id, request, auth.getName());
    }

    @GetMapping("/api/qa/reviews")
    @PreAuthorize("hasAnyRole('QA', 'AGENT')")
    public List<QaReviewResponse> reviews() {
        return qaReviewService.allReviews();
    }

    @GetMapping("/api/qa/pending")
    @PreAuthorize("hasRole('QA')")
    public List<TicketResponse> pending() {
        return qaReviewService.awaitingReview();
    }
}
