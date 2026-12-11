package com.hemanth.helpdesk.service;

import com.hemanth.helpdesk.entity.Role;
import com.hemanth.helpdesk.entity.User;
import com.hemanth.helpdesk.repository.TicketRepository;
import com.hemanth.helpdesk.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssignmentServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private TicketRepository ticketRepository;

    @InjectMocks
    private AssignmentService assignmentService;

    private final User anita = new User("Anita", "anita@x.com", "pw", Role.AGENT);
    private final User vikram = new User("Vikram", "vikram@x.com", "pw", Role.AGENT);

    @Test
    void picksTheAgentWithFewestActiveTickets() {
        when(userRepository.findByRoleOrderByIdAsc(Role.AGENT)).thenReturn(List.of(anita, vikram));
        when(ticketRepository.countByAssignedAgentAndStatusIn(eq(anita), any())).thenReturn(5L);
        when(ticketRepository.countByAssignedAgentAndStatusIn(eq(vikram), any())).thenReturn(2L);

        assertThat(assignmentService.pickLeastBusyAgent()).contains(vikram);
    }

    @Test
    void tieGoesToTheFirstAgent() {
        when(userRepository.findByRoleOrderByIdAsc(Role.AGENT)).thenReturn(List.of(anita, vikram));
        when(ticketRepository.countByAssignedAgentAndStatusIn(any(), any())).thenReturn(3L);

        assertThat(assignmentService.pickLeastBusyAgent()).contains(anita);
    }

    @Test
    void noAgentsMeansTicketStaysUnassigned() {
        when(userRepository.findByRoleOrderByIdAsc(Role.AGENT)).thenReturn(List.of());

        assertThat(assignmentService.pickLeastBusyAgent()).isEmpty();
    }
}
