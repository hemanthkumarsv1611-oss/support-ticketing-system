package com.hemanth.helpdesk.controller;

import com.hemanth.helpdesk.dto.CommentRequest;
import com.hemanth.helpdesk.dto.CommentResponse;
import com.hemanth.helpdesk.dto.CreateTicketRequest;
import com.hemanth.helpdesk.dto.StatusChangeRequest;
import com.hemanth.helpdesk.dto.TicketResponse;
import com.hemanth.helpdesk.entity.TicketStatus;
import com.hemanth.helpdesk.service.TicketService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    public TicketResponse create(@Valid @RequestBody CreateTicketRequest request, Authentication auth) {
        return ticketService.create(request, auth.getName());
    }

    /** What each user sees depends on their role. Optional filter: ?status=OPEN */
    @GetMapping
    public List<TicketResponse> list(@RequestParam(required = false) TicketStatus status, Authentication auth) {
        return ticketService.list(auth.getName(), status);
    }

    @GetMapping("/{id}")
    public TicketResponse get(@PathVariable Long id, Authentication auth) {
        return ticketService.get(id, auth.getName());
    }

    @PatchMapping("/{id}/status")
    public TicketResponse changeStatus(@PathVariable Long id, @Valid @RequestBody StatusChangeRequest request,
                                       Authentication auth) {
        return ticketService.changeStatus(id, request, auth.getName());
    }

    @GetMapping("/{id}/comments")
    public List<CommentResponse> comments(@PathVariable Long id, Authentication auth) {
        return ticketService.comments(id, auth.getName());
    }

    @PostMapping("/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse addComment(@PathVariable Long id, @Valid @RequestBody CommentRequest request,
                                      Authentication auth) {
        return ticketService.addComment(id, request, auth.getName());
    }
}
