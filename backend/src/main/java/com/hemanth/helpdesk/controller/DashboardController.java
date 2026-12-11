package com.hemanth.helpdesk.controller;

import com.hemanth.helpdesk.dto.DashboardResponse;
import com.hemanth.helpdesk.dto.NotificationResponse;
import com.hemanth.helpdesk.repository.NotificationRepository;
import com.hemanth.helpdesk.service.DashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class DashboardController {

    private final DashboardService dashboardService;
    private final NotificationRepository notificationRepository;

    public DashboardController(DashboardService dashboardService, NotificationRepository notificationRepository) {
        this.dashboardService = dashboardService;
        this.notificationRepository = notificationRepository;
    }

    @GetMapping("/api/dashboard")
    @PreAuthorize("hasAnyRole('AGENT', 'QA')")
    public DashboardResponse dashboard() {
        return dashboardService.build();
    }

    @GetMapping("/api/notifications")
    public List<NotificationResponse> notifications(Authentication auth) {
        return notificationRepository.findTop50ByRecipientEmailOrderByCreatedAtDescIdDesc(auth.getName()).stream()
                .map(NotificationResponse::from)
                .toList();
    }
}
