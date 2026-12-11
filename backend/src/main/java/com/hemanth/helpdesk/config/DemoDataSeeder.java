package com.hemanth.helpdesk.config;

import com.hemanth.helpdesk.dto.CreateTicketRequest;
import com.hemanth.helpdesk.dto.StatusChangeRequest;
import com.hemanth.helpdesk.entity.Priority;
import com.hemanth.helpdesk.entity.Role;
import com.hemanth.helpdesk.entity.TicketStatus;
import com.hemanth.helpdesk.entity.User;
import com.hemanth.helpdesk.repository.UserRepository;
import com.hemanth.helpdesk.service.TicketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Demo users and a few tickets so the app has something to show on first start.
 * Every demo user's password is "password". Turned off in tests (helpdesk.seed-demo-data=false).
 */
@Component
@ConditionalOnProperty(name = "helpdesk.seed-demo-data", havingValue = "true", matchIfMissing = true)
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TicketService ticketService;

    public DemoDataSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder,
                          TicketService ticketService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.ticketService = ticketService;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }
        String pw = passwordEncoder.encode("password");
        userRepository.save(new User("Anita (Agent)", "anita@helpdesk.com", pw, Role.AGENT));
        userRepository.save(new User("Vikram (Agent)", "vikram@helpdesk.com", pw, Role.AGENT));
        userRepository.save(new User("Lakshmi (QA)", "qa@helpdesk.com", pw, Role.QA));
        userRepository.save(new User("Ravi Kumar", "ravi@customer.com", pw, Role.CUSTOMER));
        userRepository.save(new User("Priya S", "priya@customer.com", pw, Role.CUSTOMER));

        var t1 = ticketService.create(new CreateTicketRequest("Cannot log in to mobile app",
                "The app says 'session expired' right after I enter my OTP.", "Login", Priority.HIGH),
                "ravi@customer.com");
        ticketService.create(new CreateTicketRequest("Charged twice for one order",
                "Order #4521 shows two debits of Rs 1,299 on my card statement.", "Billing", Priority.URGENT),
                "priya@customer.com");
        ticketService.create(new CreateTicketRequest("How do I change my delivery address?",
                "I moved recently and want future orders to go to my new address.", "Account", Priority.LOW),
                "ravi@customer.com");

        // Walk the first ticket to RESOLVED so it shows up for QA review
        String agent = t1.agentEmail();
        ticketService.changeStatus(t1.id(), new StatusChangeRequest(TicketStatus.IN_PROGRESS,
                "Looking into the OTP flow"), agent);
        ticketService.changeStatus(t1.id(), new StatusChangeRequest(TicketStatus.RESOLVED,
                "Cleared stale session token. Please try again."), agent);

        log.info("Demo data loaded. Log in with any demo user, password 'password'.");
    }
}
