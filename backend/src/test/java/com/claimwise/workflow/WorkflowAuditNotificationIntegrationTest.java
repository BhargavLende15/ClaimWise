package com.claimwise.workflow;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.claimwise.identity.config.DemoDataSeeder;
import com.claimwise.identity.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WorkflowAuditNotificationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Test
    void approvalWorkflowRecordsAuditEventsNotesAndNotifications() throws Exception {
        Cookie customerSession = login(DemoDataSeeder.CUSTOMER_EMAIL);
        Cookie officerSession = login(DemoDataSeeder.OFFICER_EMAIL);
        Cookie investigatorSession = login(DemoDataSeeder.INVESTIGATOR_EMAIL);
        UUID investigatorId = userRepository.findByEmail(DemoDataSeeder.INVESTIGATOR_EMAIL).orElseThrow().getId();

        String claimId = findClaimIdByStatus(officerSession, "UNDER_REVIEW");

        // Customer cannot access staff approval actions, audit log, or workload
        mockMvc.perform(post("/api/v1/claims/" + claimId + "/approve")
                        .with(csrf())
                        .cookie(customerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new DecisionBody("self approve", null))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/audit-events").cookie(customerSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/claims/workload").cookie(customerSession))
                .andExpect(status().isForbidden());

        // Investigator cannot approve, reject, or settle
        mockMvc.perform(post("/api/v1/claims/" + claimId + "/approve")
                        .with(csrf())
                        .cookie(investigatorSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new DecisionBody("nope", null))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/claims/" + claimId + "/reject")
                        .with(csrf())
                        .cookie(investigatorSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new DecisionBody("nope", null))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/claims/" + claimId + "/settle")
                        .with(csrf())
                        .cookie(investigatorSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"nope\"}"))
                .andExpect(status().isForbidden());

        // Internal note hidden from customer; public note visible + notifies customer
        mockMvc.perform(post("/api/v1/claims/" + claimId + "/notes")
                        .with(csrf())
                        .cookie(officerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new NoteBody("INTERNAL_ONLY_CHECK", true))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.internalOnly").value(true));

        mockMvc.perform(post("/api/v1/claims/" + claimId + "/notes")
                        .with(csrf())
                        .cookie(officerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new NoteBody("PUBLIC_UPDATE_NOTE", false))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.internalOnly").value(false));

        mockMvc.perform(get("/api/v1/claims/" + claimId + "/notes").cookie(customerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].content", hasItem("PUBLIC_UPDATE_NOTE")))
                .andExpect(jsonPath("$[*].content", not(hasItem("INTERNAL_ONLY_CHECK"))));

        mockMvc.perform(get("/api/v1/claims/" + claimId + "/notes").cookie(officerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].content", hasItem("INTERNAL_ONLY_CHECK")));

        // Mandatory reason validation
        mockMvc.perform(post("/api/v1/claims/" + claimId + "/approve")
                        .with(csrf())
                        .cookie(officerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new DecisionBody("   ", new BigDecimal("1000")))))
                .andExpect(status().isBadRequest());

        // Request additional info -> customer receives notification -> customer resubmits
        mockMvc.perform(post("/api/v1/claims/" + claimId + "/request-info")
                        .with(csrf())
                        .cookie(officerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new DecisionBody("Please upload itemized invoice", null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ADDITIONAL_INFORMATION_REQUIRED"));

        mockMvc.perform(get("/api/v1/notifications/unread-count").cookie(customerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount", greaterThanOrEqualTo(1)));

        mockMvc.perform(post("/api/v1/claims/" + claimId + "/submit")
                        .with(csrf())
                        .cookie(customerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Uploaded itemized invoice\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"));

        // Move forward to UNDER_REVIEW, escalate to investigation, approve, and settle
        mockMvc.perform(post("/api/v1/claims/" + claimId + "/transition")
                        .with(csrf())
                        .cookie(officerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetStatus\":\"DOCUMENT_PROCESSING\",\"note\":\"Checking new invoice\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/claims/" + claimId + "/transition")
                        .with(csrf())
                        .cookie(officerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetStatus\":\"UNDER_REVIEW\",\"note\":\"Back in review\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/claims/" + claimId + "/escalate-investigation")
                        .with(csrf())
                        .cookie(officerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new EscalateBody("Verify billed procedures", investigatorId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INVESTIGATION_REQUIRED"))
                .andExpect(jsonPath("$.assignedInvestigator.email").value(DemoDataSeeder.INVESTIGATOR_EMAIL));

        // Investigator received assignment notification
        mockMvc.perform(get("/api/v1/notifications").cookie(investigatorSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].type", hasItem("ASSIGNED")));

        // Officer approves and settles with recorded reason
        mockMvc.perform(post("/api/v1/claims/" + claimId + "/approve")
                        .with(csrf())
                        .cookie(officerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new DecisionBody("Verified all procedures", new BigDecimal("13600.00")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(post("/api/v1/claims/" + claimId + "/settle")
                        .with(csrf())
                        .cookie(officerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"ACH payout initiated\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SETTLED"));

        // Immutable audit events recorded for claim
        mockMvc.perform(get("/api/v1/claims/" + claimId + "/audit-events").cookie(officerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].action", hasItem("INFO_REQUESTED")))
                .andExpect(jsonPath("$[*].action", hasItem("INVESTIGATION_ESCALATED")))
                .andExpect(jsonPath("$[*].action", hasItem("CLAIM_APPROVED")))
                .andExpect(jsonPath("$[*].action", hasItem("CLAIM_SETTLED")))
                .andExpect(jsonPath("$[0].actor.email").value(DemoDataSeeder.OFFICER_EMAIL));

        // Customer marks all notifications read
        mockMvc.perform(post("/api/v1/notifications/read-all")
                        .with(csrf())
                        .cookie(customerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updated", greaterThanOrEqualTo(1)));
        mockMvc.perform(get("/api/v1/notifications/unread-count").cookie(customerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(0));

        // Staff workload overview
        mockMvc.perform(get("/api/v1/claims/workload").cookie(officerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.officers", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.investigators", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.officers[0].name", containsString("Officer")));
    }

    @Test
    void investigatorCanCompleteInvestigationWithRecommendation() throws Exception {
        Cookie officerSession = login(DemoDataSeeder.OFFICER_EMAIL);
        Cookie investigatorSession = login(DemoDataSeeder.INVESTIGATOR_EMAIL);
        Cookie customerSession = login(DemoDataSeeder.CUSTOMER_EMAIL);

        String claimId = findClaimIdByStatus(investigatorSession, "INVESTIGATION_REQUIRED");

        // Customer cannot complete investigation
        mockMvc.perform(post("/api/v1/claims/" + claimId + "/complete-investigation")
                        .with(csrf())
                        .cookie(customerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CompleteInvestigationBody("looks good", "APPROVE"))))
                .andExpect(status().isForbidden());

        // Blank findings rejected
        mockMvc.perform(post("/api/v1/claims/" + claimId + "/complete-investigation")
                        .with(csrf())
                        .cookie(investigatorSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CompleteInvestigationBody("   ", "APPROVE"))))
                .andExpect(status().isBadRequest());

        // Invalid recommendation rejected
        mockMvc.perform(post("/api/v1/claims/" + claimId + "/complete-investigation")
                        .with(csrf())
                        .cookie(investigatorSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CompleteInvestigationBody("Verified", "SETTLE"))))
                .andExpect(status().isBadRequest());

        // Investigator returns claim to UNDER_REVIEW with recommendation
        mockMvc.perform(post("/api/v1/claims/" + claimId + "/complete-investigation")
                        .with(csrf())
                        .cookie(investigatorSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CompleteInvestigationBody("Plumber report confirms sudden burst.", "APPROVE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNDER_REVIEW"));

        // Repeating on UNDER_REVIEW is rejected with 409 Conflict
        mockMvc.perform(post("/api/v1/claims/" + claimId + "/complete-investigation")
                        .with(csrf())
                        .cookie(investigatorSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CompleteInvestigationBody("Duplicate submit", "APPROVE"))))
                .andExpect(status().isConflict());

        // Audit event recorded with actor = investigator
        mockMvc.perform(get("/api/v1/claims/" + claimId + "/audit-events").cookie(officerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].action", hasItem("INVESTIGATION_COMPLETED")))
                .andExpect(jsonPath("$[0].actor.email").value(DemoDataSeeder.INVESTIGATOR_EMAIL));

        // Officer notified of completed investigation
        mockMvc.perform(get("/api/v1/notifications").cookie(officerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].title", hasItem(containsString("Investigation completed"))));
    }

    private String findClaimIdByStatus(Cookie session, String status) throws Exception {
        MvcResult res = mockMvc.perform(get("/api/v1/claims")
                        .param("status", status)
                        .cookie(session))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
        return root.get("content").get(0).get("id").asText();
    }

    private Cookie login(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginBody(email, DemoDataSeeder.PASSWORD))))
                .andExpect(status().isOk())
                .andReturn();
        return result.getResponse().getCookie("claimwise_access");
    }

    private record LoginBody(String email, String password) {
    }

    private record DecisionBody(String reason, BigDecimal approvedAmount) {
    }

    private record EscalateBody(String reason, UUID investigatorId) {
    }

    private record CompleteInvestigationBody(String findings, String recommendation) {
    }

    private record NoteBody(String content, boolean internalOnly) {
    }
}
