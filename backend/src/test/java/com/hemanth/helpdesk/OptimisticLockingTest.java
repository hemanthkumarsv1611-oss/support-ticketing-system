package com.hemanth.helpdesk;

import com.hemanth.helpdesk.entity.Priority;
import com.hemanth.helpdesk.entity.Role;
import com.hemanth.helpdesk.entity.Ticket;
import com.hemanth.helpdesk.entity.TicketStatus;
import com.hemanth.helpdesk.entity.User;
import com.hemanth.helpdesk.repository.TicketRepository;
import com.hemanth.helpdesk.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Two agents open the same ticket, both change it, both save. The first save wins; the second
 * is refused because the ticket's @Version no longer matches. Nobody's change is silently lost.
 * Uses its own database so the committed data cannot affect the other tests.
 */
@SpringBootTest(properties = {
        "helpdesk.seed-demo-data=false",
        "helpdesk.sla.check-interval-ms=3600000",
        "spring.datasource.url=jdbc:h2:mem:optimistic-test;DB_CLOSE_DELAY=-1"})
class OptimisticLockingTest {

    @Autowired
    private TicketRepository ticketRepository;
    @Autowired
    private UserRepository userRepository;

    @Test
    void secondConcurrentSaveIsRejected() {
        User customer = userRepository.save(new User("Ravi", "ravi-lock@test.com", "pw", Role.CUSTOMER));
        LocalDateTime now = LocalDateTime.now();
        Long id = ticketRepository.save(new Ticket("Lock test", "Two agents edit at once", "Test",
                Priority.MEDIUM, customer, now)).getId();

        // Each "agent" loads their own copy of the same row (version 0)
        Ticket agentOneCopy = ticketRepository.findById(id).orElseThrow();
        Ticket agentTwoCopy = ticketRepository.findById(id).orElseThrow();

        agentOneCopy.changeStatus(TicketStatus.IN_PROGRESS, now.plusMinutes(5));
        ticketRepository.save(agentOneCopy); // version becomes 1

        agentTwoCopy.changeStatus(TicketStatus.ESCALATED, now.plusMinutes(6));
        assertThatThrownBy(() -> ticketRepository.save(agentTwoCopy))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);

        Ticket stored = ticketRepository.findById(id).orElseThrow();
        assertThat(stored.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(stored.getVersion()).isEqualTo(1L);
    }
}
