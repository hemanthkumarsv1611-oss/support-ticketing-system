package com.hemanth.helpdesk.service;

import com.hemanth.helpdesk.dto.DashboardResponse;
import com.hemanth.helpdesk.entity.Ticket;
import com.hemanth.helpdesk.entity.TicketStatus;
import com.hemanth.helpdesk.repository.QaReviewRepository;
import com.hemanth.helpdesk.repository.TicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Builds the operations dashboard from aggregate queries. */
@Service
public class DashboardService {

    private final TicketRepository ticketRepository;
    private final QaReviewRepository reviewRepository;

    public DashboardService(TicketRepository ticketRepository, QaReviewRepository reviewRepository) {
        this.ticketRepository = ticketRepository;
        this.reviewRepository = reviewRepository;
    }

    @Transactional(readOnly = true)
    public DashboardResponse build() {
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (TicketStatus status : TicketStatus.values()) {
            byStatus.put(status.name(), 0L);
        }
        for (Object[] row : ticketRepository.countGroupedByStatus()) {
            byStatus.put(((TicketStatus) row[0]).name(), (Long) row[1]);
        }
        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();
        long active = AssignmentService.ACTIVE.stream().mapToLong(s -> byStatus.get(s.name())).sum();

        long breaches = ticketRepository.countBySlaBreachedTrue();
        double compliance = total == 0 ? 100.0 : round((total - breaches) * 100.0 / total);

        List<Ticket> resolved = ticketRepository.findByResolvedAtIsNotNull();
        double avgResolutionHours = resolved.isEmpty() ? 0.0 : round(resolved.stream()
                .mapToLong(t -> Duration.between(t.getCreatedAt(), t.getResolvedAt()).toMinutes())
                .average()
                .orElse(0) / 60.0);

        Double avgQa = reviewRepository.averageScore();

        return new DashboardResponse(
                total,
                active,
                byStatus,
                breaches,
                compliance,
                avgResolutionHours,
                avgQa == null ? 0.0 : round(avgQa),
                ticketRepository.findAwaitingQaReview(TicketService.FINISHED).size(),
                ticketRepository.agentWorkloads(AssignmentService.ACTIVE));
    }

    private static double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
