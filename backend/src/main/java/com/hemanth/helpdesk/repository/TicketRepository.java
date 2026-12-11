package com.hemanth.helpdesk.repository;

import com.hemanth.helpdesk.dto.AgentWorkload;
import com.hemanth.helpdesk.entity.Ticket;
import com.hemanth.helpdesk.entity.TicketStatus;
import com.hemanth.helpdesk.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findByCustomer_EmailOrderByCreatedAtDesc(String email);

    List<Ticket> findByAssignedAgent_EmailOrderBySlaDueAtAsc(String email);

    List<Ticket> findByStatusInOrderByUpdatedAtDesc(Collection<TicketStatus> statuses);

    /** Used by auto-assignment: how many unfinished tickets an agent already has. */
    long countByAssignedAgentAndStatusIn(User agent, Collection<TicketStatus> statuses);

    /** Used by the SLA monitor: unfinished tickets past their deadline and not yet flagged. */
    List<Ticket> findByStatusInAndSlaDueAtBeforeAndSlaBreachedFalse(Collection<TicketStatus> statuses,
                                                                    LocalDateTime now);

    /** Resolved or closed tickets that no QA reviewer has audited yet. */
    @Query("select t from Ticket t where t.status in :statuses "
            + "and not exists (select r from QaReview r where r.ticket = t) order by t.resolvedAt asc")
    List<Ticket> findAwaitingQaReview(@Param("statuses") Collection<TicketStatus> statuses);

    // ---------- dashboard aggregates ----------

    @Query("select t.status, count(t) from Ticket t group by t.status")
    List<Object[]> countGroupedByStatus();

    long countBySlaBreachedTrue();

    List<Ticket> findByResolvedAtIsNotNull();

    /** One row per agent: total tickets, active tickets, SLA breaches (JPQL constructor expression). */
    @Query("select new com.hemanth.helpdesk.dto.AgentWorkload(a.name, count(t), "
            + "sum(case when t.status in :active then 1 else 0 end), "
            + "sum(case when t.slaBreached = true then 1 else 0 end)) "
            + "from Ticket t join t.assignedAgent a group by a.name order by a.name")
    List<AgentWorkload> agentWorkloads(@Param("active") Collection<TicketStatus> active);
}
