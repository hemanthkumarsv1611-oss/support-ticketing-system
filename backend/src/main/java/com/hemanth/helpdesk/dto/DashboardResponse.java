package com.hemanth.helpdesk.dto;

import java.util.List;
import java.util.Map;

public record DashboardResponse(
        long totalTickets,
        long activeTickets,
        Map<String, Long> ticketsByStatus,
        long slaBreaches,
        double slaComplianceRate,
        double averageResolutionHours,
        double averageQaScore,
        long ticketsAwaitingQa,
        List<AgentWorkload> agents) {
}
