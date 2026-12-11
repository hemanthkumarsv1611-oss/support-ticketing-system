package com.hemanth.helpdesk.dto;

/** One row of the dashboard's agent table, built directly by a JPQL constructor expression. */
public record AgentWorkload(String agentName, Long totalTickets, Long activeTickets, Long slaBreaches) {
}
