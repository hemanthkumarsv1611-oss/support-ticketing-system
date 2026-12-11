package com.hemanth.helpdesk;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hemanth.helpdesk.entity.Priority;
import com.hemanth.helpdesk.entity.Role;
import com.hemanth.helpdesk.entity.User;
import com.hemanth.helpdesk.repository.UserRepository;
import com.hemanth.helpdesk.service.SlaMonitorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end tests through HTTP, security and the database. @Transactional rolls every test
 * back, so each one starts from an empty database with only the users created in setUp().
 */
@SpringBootTest(properties = {"helpdesk.seed-demo-data=false", "helpdesk.sla.check-interval-ms=3600000"})
@AutoConfigureMockMvc
@Transactional
class HelpdeskApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private SlaMonitorService slaMonitorService;

    private final RequestPostProcessor ravi = httpBasic("ravi@test.com", "password");
    private final RequestPostProcessor priya = httpBasic("priya@test.com", "password");
    private final RequestPostProcessor anita = httpBasic("anita@test.com", "password");
    private final RequestPostProcessor vikram = httpBasic("vikram@test.com", "password");
    private final RequestPostProcessor qa = httpBasic("qa@test.com", "password");

    @BeforeEach
    void setUp() {
        String pw = passwordEncoder.encode("password");
        userRepository.save(new User("Anita", "anita@test.com", pw, Role.AGENT));
        userRepository.save(new User("Vikram", "vikram@test.com", pw, Role.AGENT));
        userRepository.save(new User("Lakshmi", "qa@test.com", pw, Role.QA));
        userRepository.save(new User("Ravi", "ravi@test.com", pw, Role.CUSTOMER));
        userRepository.save(new User("Priya", "priya@test.com", pw, Role.CUSTOMER));
    }

    // ---------- helpers ----------

    private JsonNode createTicket(RequestPostProcessor customer, String title, Priority priority) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/tickets").with(customer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", title, "description", "Details of " + title,
                                "category", "General", "priority", priority.name()))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private void changeStatus(RequestPostProcessor user, long id, String status, int expected) throws Exception {
        mockMvc.perform(patch("/api/tickets/" + id + "/status").with(user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", status, "note", "moving to " + status))))
                .andExpect(status().is(expected));
    }

    private RequestPostProcessor agentOf(JsonNode ticket) {
        return "anita@test.com".equals(ticket.get("agentEmail").asText()) ? anita : vikram;
    }

    private String json(Object body) throws Exception {
        return objectMapper.writeValueAsString(body);
    }

    private Map<String, Object> qaChecklist(boolean professionalTone) {
        return Map.of("acknowledgedPromptly", true, "identifiedRootCause", true, "resolvedCorrectly", true,
                "followedProcess", true, "professionalTone", professionalTone, "remarks", "Good handling");
    }

    // ---------- tests ----------

    @Test
    void newTicketGoesToTheLeastBusyAgent() throws Exception {
        JsonNode first = createTicket(ravi, "First issue", Priority.MEDIUM);
        JsonNode second = createTicket(ravi, "Second issue", Priority.MEDIUM);

        // Both agents start empty: first ticket to Anita (tie -> first agent), second to Vikram
        assertThat(first.get("agentEmail").asText()).isEqualTo("anita@test.com");
        assertThat(second.get("agentEmail").asText()).isEqualTo("vikram@test.com");
        assertThat(first.get("status").asText()).isEqualTo("OPEN");
    }

    @Test
    void fullLifecycle_agentResolves_customerCloses_historyIsKept() throws Exception {
        JsonNode ticket = createTicket(ravi, "App crashes on start", Priority.HIGH);
        long id = ticket.get("id").asLong();
        RequestPostProcessor agent = agentOf(ticket);

        changeStatus(agent, id, "IN_PROGRESS", 200);
        mockMvc.perform(post("/api/tickets/" + id + "/comments").with(ravi)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("message", "It happens on Android 14"))))
                .andExpect(status().isCreated());
        changeStatus(agent, id, "RESOLVED", 200);
        changeStatus(ravi, id, "CLOSED", 200);

        mockMvc.perform(get("/api/tickets/" + id).with(ravi))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"))
                .andExpect(jsonPath("$.slaBreached").value(false));

        // 3 status changes + 1 customer comment, oldest first
        mockMvc.perform(get("/api/tickets/" + id + "/comments").with(ravi))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].message", containsString("OPEN to IN_PROGRESS")))
                .andExpect(jsonPath("$[1].message").value("It happens on Android 14"));
    }

    @Test
    void invalidStatusJumpIsRejected() throws Exception {
        JsonNode ticket = createTicket(ravi, "Password reset email missing", Priority.LOW);
        changeStatus(agentOf(ticket), ticket.get("id").asLong(), "CLOSED", 400);
    }

    @Test
    void customerCannotResolveTheirOwnTicket() throws Exception {
        JsonNode ticket = createTicket(ravi, "Refund not received", Priority.MEDIUM);
        changeStatus(ravi, ticket.get("id").asLong(), "ESCALATED", 403);
    }

    @Test
    void customerCannotSeeAnotherCustomersTicket() throws Exception {
        JsonNode ticket = createTicket(ravi, "Private issue", Priority.LOW);
        mockMvc.perform(get("/api/tickets/" + ticket.get("id").asLong()).with(priya))
                .andExpect(status().isForbidden());
    }

    @Test
    void agentCannotRaiseTickets() throws Exception {
        mockMvc.perform(post("/api/tickets").with(anita)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", "x", "description", "y", "category", "z", "priority", "LOW"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void missingOrWrongCredentialsGive401() throws Exception {
        mockMvc.perform(get("/api/tickets")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/tickets").with(httpBasic("ravi@test.com", "wrong")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void customerCanRegisterAndLogIn() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Meena", "email", "meena@test.com", "password", "secret123"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CUSTOMER"));

        mockMvc.perform(get("/api/auth/me").with(httpBasic("meena@test.com", "secret123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Meena"));
    }

    @Test
    void invalidTicketInputGives400() throws Exception {
        mockMvc.perform(post("/api/tickets").with(ravi)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", "", "description", "y", "category", "z", "priority", "LOW"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("title")));
    }

    @Test
    void qaReviewRules_onlyFinishedTickets_onlyOnce_andScoreOnDashboard() throws Exception {
        JsonNode ticket = createTicket(ravi, "Wrong item delivered", Priority.HIGH);
        long id = ticket.get("id").asLong();
        RequestPostProcessor agent = agentOf(ticket);

        // Not resolved yet -> cannot review
        mockMvc.perform(post("/api/tickets/" + id + "/qa-review").with(qa)
                        .contentType(MediaType.APPLICATION_JSON).content(json(qaChecklist(true))))
                .andExpect(status().isConflict());

        changeStatus(agent, id, "IN_PROGRESS", 200);
        changeStatus(agent, id, "RESOLVED", 200);

        mockMvc.perform(get("/api/qa/pending").with(qa))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(post("/api/tickets/" + id + "/qa-review").with(qa)
                        .contentType(MediaType.APPLICATION_JSON).content(json(qaChecklist(false))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.score").value(80));

        // Second review of the same ticket is refused
        mockMvc.perform(post("/api/tickets/" + id + "/qa-review").with(qa)
                        .contentType(MediaType.APPLICATION_JSON).content(json(qaChecklist(true))))
                .andExpect(status().isConflict());

        // Only QA may review
        mockMvc.perform(post("/api/tickets/" + id + "/qa-review").with(agent)
                        .contentType(MediaType.APPLICATION_JSON).content(json(qaChecklist(true))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/dashboard").with(qa))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTickets").value(1))
                .andExpect(jsonPath("$.ticketsByStatus.RESOLVED").value(1))
                .andExpect(jsonPath("$.averageQaScore").value(80.0))
                .andExpect(jsonPath("$.ticketsAwaitingQa").value(0))
                .andExpect(jsonPath("$.slaComplianceRate").value(100.0));
    }

    @Test
    void slaMonitorEscalatesOverdueTicketsAndNotifiesAgent() throws Exception {
        JsonNode urgent = createTicket(priya, "Payment failed but money debited", Priority.URGENT);
        JsonNode low = createTicket(ravi, "Change my phone number", Priority.LOW);
        long urgentId = urgent.get("id").asLong();
        RequestPostProcessor agent = agentOf(urgent);

        // 5 hours later: the URGENT ticket (4h SLA) is overdue, the LOW one (72h) is not
        int flagged = slaMonitorService.checkSlaBreaches(LocalDateTime.now().plusHours(5));
        assertThat(flagged).isEqualTo(1);

        mockMvc.perform(get("/api/tickets/" + urgentId).with(agent))
                .andExpect(jsonPath("$.status").value("ESCALATED"))
                .andExpect(jsonPath("$.slaBreached").value(true));
        mockMvc.perform(get("/api/tickets/" + low.get("id").asLong()).with(agentOf(low)))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.slaBreached").value(false));

        mockMvc.perform(get("/api/notifications").with(agent))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].message", containsString("SLA breached on ticket #" + urgentId)));

        mockMvc.perform(get("/api/dashboard").with(agent))
                .andExpect(jsonPath("$.slaBreaches").value(1))
                .andExpect(jsonPath("$.slaComplianceRate").value(50.0));
    }

    @Test
    void customersCannotOpenTheDashboard() throws Exception {
        mockMvc.perform(get("/api/dashboard").with(ravi)).andExpect(status().isForbidden());
    }
}
