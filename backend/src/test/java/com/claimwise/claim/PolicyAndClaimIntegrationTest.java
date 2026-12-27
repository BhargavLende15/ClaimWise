package com.claimwise.claim;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.claimwise.claim.domain.ClaimStatus;
import com.claimwise.identity.config.DemoDataSeeder;
import com.claimwise.identity.repository.UserRepository;
import com.claimwise.policy.domain.PolicyStatus;
import com.claimwise.policy.domain.PolicyType;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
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
class PolicyAndClaimIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Test
    void customerViewsOwnPoliciesAndCannotCreatePolicy() throws Exception {
        Cookie customerSession = login(DemoDataSeeder.CUSTOMER_EMAIL);

        mockMvc.perform(get("/api/v1/policies").cookie(customerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(4)))
                .andExpect(jsonPath("$.content[*].policyNumber", hasItem("POL-AUTO-2026-1001")));

        UUID customerId = userRepository.findByEmail(DemoDataSeeder.CUSTOMER_EMAIL).orElseThrow().getId();
        mockMvc.perform(post("/api/v1/policies")
                        .with(csrf())
                        .cookie(customerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreatePolicyBody(
                                customerId,
                                PolicyType.AUTO,
                                "Unauthorized Policy",
                                "Should fail",
                                new BigDecimal("10000"),
                                new BigDecimal("500"),
                                new BigDecimal("5000"),
                                LocalDate.now(),
                                LocalDate.now().plusYears(1),
                                List.of("Collision"),
                                List.of()
                        ))))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCreatesAndSuspendsPolicy() throws Exception {
        Cookie adminSession = login(DemoDataSeeder.ADMIN_EMAIL);
        UUID customerId = userRepository.findByEmail(DemoDataSeeder.CUSTOMER_EMAIL).orElseThrow().getId();

        MvcResult created = mockMvc.perform(post("/api/v1/policies")
                        .with(csrf())
                        .cookie(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreatePolicyBody(
                                customerId,
                                PolicyType.LIFE,
                                "Term Life Essential",
                                "Core term life coverage.",
                                new BigDecimal("500000"),
                                new BigDecimal("0"),
                                new BigDecimal("500000"),
                                LocalDate.of(2026, 1, 1),
                                LocalDate.of(2036, 12, 31),
                                List.of("Accidental death benefit", "Natural death benefit"),
                                List.of("Misrepresentation during underwriting")
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.policyType").value("LIFE"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.coverages", hasSize(2)))
                .andReturn();

        String policyId = readJson(created).get("id").asText();
        mockMvc.perform(patch("/api/v1/policies/" + policyId + "/status")
                        .with(csrf())
                        .cookie(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateStatusBody(PolicyStatus.SUSPENDED))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUSPENDED"));
    }

    @Test
    void fullClaimLifecycleWithOwnershipAndTransitionGuards() throws Exception {
        Cookie customerSession = login(DemoDataSeeder.CUSTOMER_EMAIL);
        Cookie officerSession = login(DemoDataSeeder.OFFICER_EMAIL);
        Cookie investigatorSession = login(DemoDataSeeder.INVESTIGATOR_EMAIL);

        // Register a separate customer to verify cross-customer isolation
        Cookie otherCustomerSession = registerCustomer("other." + System.nanoTime() + "@example.com");

        // Get demo customer's active auto policy ID
        MvcResult policiesRes = mockMvc.perform(get("/api/v1/policies")
                        .param("policyType", "AUTO")
                        .cookie(customerSession))
                .andExpect(status().isOk())
                .andReturn();
        String policyId = readJson(policiesRes).get("content").get(0).get("id").asText();

        // Other customer cannot view the policy or submit claim against it
        mockMvc.perform(get("/api/v1/policies/" + policyId).cookie(otherCustomerSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/claims")
                        .with(csrf())
                        .cookie(otherCustomerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateClaimBody(
                                UUID.fromString(policyId),
                                "Invalid claim",
                                "Trying to claim on someone else policy",
                                LocalDate.now().minusDays(1),
                                "Unknown",
                                new BigDecimal("500"),
                                true
                        ))))
                .andExpect(status().isForbidden());

        // Customer creates DRAFT claim
        MvcResult draftRes = mockMvc.perform(post("/api/v1/claims")
                        .with(csrf())
                        .cookie(customerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateClaimBody(
                                UUID.fromString(policyId),
                                "Windshield crack",
                                "Rock hit windshield on highway.",
                                LocalDate.now().minusDays(2),
                                "I-95 Mile 42",
                                new BigDecimal("650.00"),
                                false
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.allowedNextStatuses", hasItem("SUBMITTED")))
                .andReturn();
        String claimId = readJson(draftRes).get("id").asText();

        // Officer cannot view DRAFT claim
        mockMvc.perform(get("/api/v1/claims/" + claimId).cookie(officerSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/claims").cookie(officerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", not(hasItem(claimId))));

        // Customer edits DRAFT claim
        mockMvc.perform(put("/api/v1/claims/" + claimId)
                        .with(csrf())
                        .cookie(customerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateClaimBody(
                                "Cracked front windshield",
                                "Rock struck front windshield while driving northbound on I-95.",
                                LocalDate.now().minusDays(2),
                                "I-95 Mile 42 North",
                                new BigDecimal("720.00")
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Cracked front windshield"))
                .andExpect(jsonPath("$.claimedAmount").value(720.0));

        // Customer submits DRAFT claim
        mockMvc.perform(post("/api/v1/claims/" + claimId + "/submit")
                        .with(csrf())
                        .cookie(customerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"));

        // Customer cannot transition via officer endpoint
        mockMvc.perform(post("/api/v1/claims/" + claimId + "/transition")
                        .with(csrf())
                        .cookie(customerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TransitionBody(ClaimStatus.DOCUMENT_PROCESSING, "test"))))
                .andExpect(status().isForbidden());

        // Officer cannot skip directly from SUBMITTED to APPROVED
        mockMvc.perform(post("/api/v1/claims/" + claimId + "/transition")
                        .with(csrf())
                        .cookie(officerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TransitionBody(ClaimStatus.APPROVED, "skip"))))
                .andExpect(status().isConflict());

        // Officer assigns self and investigator
        UUID officerId = userRepository.findByEmail(DemoDataSeeder.OFFICER_EMAIL).orElseThrow().getId();
        UUID investigatorId = userRepository.findByEmail(DemoDataSeeder.INVESTIGATOR_EMAIL).orElseThrow().getId();
        mockMvc.perform(post("/api/v1/claims/" + claimId + "/assign")
                        .with(csrf())
                        .cookie(officerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AssignOfficerBody(officerId, "Taking ownership"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignedOfficer.email").value(DemoDataSeeder.OFFICER_EMAIL));

        // Valid transition sequence
        mockMvc.perform(post("/api/v1/claims/" + claimId + "/transition")
                        .with(csrf())
                        .cookie(officerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TransitionBody(ClaimStatus.DOCUMENT_PROCESSING, "Queued docs"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DOCUMENT_PROCESSING"));

        mockMvc.perform(post("/api/v1/claims/" + claimId + "/transition")
                        .with(csrf())
                        .cookie(officerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TransitionBody(ClaimStatus.UNDER_REVIEW, "Review started"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNDER_REVIEW"));

        // Moving to APPROVED without remark fails with 400
        mockMvc.perform(post("/api/v1/claims/" + claimId + "/transition")
                        .with(csrf())
                        .cookie(officerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TransitionBody(ClaimStatus.APPROVED, "   "))))
                .andExpect(status().isBadRequest());

        // Escalate to investigation and assign investigator
        mockMvc.perform(post("/api/v1/claims/" + claimId + "/transition")
                        .with(csrf())
                        .cookie(officerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TransitionBody(ClaimStatus.INVESTIGATION_REQUIRED, "Checking vendor quote"))))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/claims/" + claimId + "/assign-investigator")
                        .with(csrf())
                        .cookie(officerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AssignInvestigatorBody(investigatorId, "Please verify glass invoice"))))
                .andExpect(status().isOk());

        // Investigator can read claim and history, cannot approve
        mockMvc.perform(get("/api/v1/claims/" + claimId).cookie(investigatorSession))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/claims/" + claimId + "/transition")
                        .with(csrf())
                        .cookie(investigatorSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TransitionBody(ClaimStatus.APPROVED, "No perm"))))
                .andExpect(status().isForbidden());

        // Officer approves and settles
        mockMvc.perform(post("/api/v1/claims/" + claimId + "/transition")
                        .with(csrf())
                        .cookie(officerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TransitionBody(ClaimStatus.APPROVED, "Verified windshield replacement"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(post("/api/v1/claims/" + claimId + "/transition")
                        .with(csrf())
                        .cookie(officerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TransitionBody(ClaimStatus.SETTLED, "Payout issued"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SETTLED"))
                .andExpect(jsonPath("$.allowedNextStatuses", hasSize(0)));

        // Verify history timeline recorded all events
        mockMvc.perform(get("/api/v1/claims/" + claimId + "/history").cookie(customerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(7))));

        // Stats endpoint returns live counts
        mockMvc.perform(get("/api/v1/claims/stats").cookie(officerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalClaims", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.resolvedClaims", greaterThanOrEqualTo(1)));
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

    private Cookie registerCustomer(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterBody("Pat", "Policy", email, DemoDataSeeder.PASSWORD))))
                .andExpect(status().isCreated())
                .andReturn();
        return result.getResponse().getCookie("claimwise_access");
    }

    private JsonNode readJson(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private record LoginBody(String email, String password) {
    }

    private record RegisterBody(String firstName, String lastName, String email, String password) {
    }

    private record CreatePolicyBody(
            UUID customerId,
            PolicyType policyType,
            String planName,
            String description,
            BigDecimal coverageAmount,
            BigDecimal deductible,
            BigDecimal maxClaimLimit,
            LocalDate effectiveFrom,
            LocalDate effectiveUntil,
            List<String> coverages,
            List<String> exclusions
    ) {
    }

    private record UpdateStatusBody(PolicyStatus status) {
    }

    private record CreateClaimBody(
            UUID policyId,
            String title,
            String description,
            LocalDate incidentDate,
            String incidentLocation,
            BigDecimal claimedAmount,
            boolean submitImmediately
    ) {
    }

    private record UpdateClaimBody(
            String title,
            String description,
            LocalDate incidentDate,
            String incidentLocation,
            BigDecimal claimedAmount
    ) {
    }

    private record TransitionBody(ClaimStatus targetStatus, String note) {
    }

    private record AssignOfficerBody(UUID officerId, String note) {
    }

    private record AssignInvestigatorBody(UUID investigatorId, String note) {
    }
}
