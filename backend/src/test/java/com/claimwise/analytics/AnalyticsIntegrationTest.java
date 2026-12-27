package com.claimwise.analytics;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.claimwise.identity.config.DemoDataSeeder;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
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
class AnalyticsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void returnsLiveAggregationsAndEnforcesRbac() throws Exception {
        Cookie officerSession = login(DemoDataSeeder.OFFICER_EMAIL);
        Cookie customerSession = login(DemoDataSeeder.CUSTOMER_EMAIL);

        // Staff gets full analytics overview
        mockMvc.perform(get("/api/v1/analytics/overview").cookie(officerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalClaims", greaterThanOrEqualTo(4)))
                .andExpect(jsonPath("$.totalClaimedAmount").isNumber())
                .andExpect(jsonPath("$.totalPotentialPayout").isNumber())
                .andExpect(jsonPath("$.statusDistribution.length()", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.policyTypeDistribution.length()", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.monthlyTrends.length()", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.fraudRiskDistribution.length()").value(3))
                .andExpect(jsonPath("$.officerWorkload.length()", greaterThanOrEqualTo(1)));

        // Customer blocked from staff overview, allowed on own summary
        mockMvc.perform(get("/api/v1/analytics/overview").cookie(customerSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/analytics/customer-summary").cookie(customerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalClaims", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.statusDistribution.length()", greaterThanOrEqualTo(1)));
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
}
