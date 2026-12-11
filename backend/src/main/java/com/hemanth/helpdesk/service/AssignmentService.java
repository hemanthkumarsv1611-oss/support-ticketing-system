package com.hemanth.helpdesk.service;

import com.hemanth.helpdesk.entity.Role;
import com.hemanth.helpdesk.entity.TicketStatus;
import com.hemanth.helpdesk.entity.User;
import com.hemanth.helpdesk.repository.TicketRepository;
import com.hemanth.helpdesk.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

/**
 * Picks the agent for a new ticket: the one with the fewest unfinished tickets.
 * Ties go to the agent who joined first, so the result is always predictable.
 */
@Service
public class AssignmentService {

    static final Set<TicketStatus> ACTIVE = EnumSet.of(TicketStatus.OPEN, TicketStatus.IN_PROGRESS,
            TicketStatus.ESCALATED);

    private final UserRepository userRepository;
    private final TicketRepository ticketRepository;

    public AssignmentService(UserRepository userRepository, TicketRepository ticketRepository) {
        this.userRepository = userRepository;
        this.ticketRepository = ticketRepository;
    }

    public Optional<User> pickLeastBusyAgent() {
        return userRepository.findByRoleOrderByIdAsc(Role.AGENT).stream()
                .min(Comparator.comparingLong(agent -> ticketRepository.countByAssignedAgentAndStatusIn(agent, ACTIVE)));
    }
}
