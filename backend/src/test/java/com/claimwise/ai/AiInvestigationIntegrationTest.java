package com.claimwise.ai;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.claimwise.ai.service.AiModelProvider;
import com.claimwise.ai.service.AiModelProvider.EmbeddingResult;
import com.claimwise.ai.service.AiModelProvider.ProviderResult;
import com.claimwise.identity.config.DemoDataSeeder;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AiInvestigationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AiModelProvider aiModelProvider;

    @Test
    void generatesPersistsAndHandlesAiFailuresGracefully() throws Exception {
        when(aiModelProvider.providerName()).thenReturn("ollama");
        when(aiModelProvider.chatModel()).thenReturn("qwen2.5:3b");
        when(aiModelProvider.embeddingModel()).thenReturn("nomic-embed-text");
        when(aiModelProvider.isAvailable()).thenReturn(true);
        when(aiModelProvider.generateEmbedding(anyString())).thenReturn(EmbeddingResult.ok(new float[]{0.2f, 0.8f, 0.1f}));

        Cookie officerSession = login(DemoDataSeeder.OFFICER_EMAIL);
        Cookie customerSession = login(DemoDataSeeder.CUSTOMER_EMAIL);

        String claimA = findClaimIdByStatus(officerSession, "UNDER_REVIEW");
        String claimB = findClaimIdByStatus(officerSession, "INVESTIGATION_REQUIRED");

        // Customer blocked from AI endpoints
        mockMvc.perform(get("/api/v1/ai/status").cookie(customerSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/claims/" + claimA + "/ai-investigation")
                        .with(csrf())
                        .cookie(customerSession))
                .andExpect(status().isForbidden());

        // Officer checks AI status
        mockMvc.perform(get("/api/v1/ai/status").cookie(officerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.chatModel").value("qwen2.5:3b"));

        // Index claim B first to test RAG retrieval
        mockMvc.perform(post("/api/v1/claims/" + claimB + "/ai-investigation/index")
                        .with(csrf())
                        .cookie(officerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.indexed").value(true));

        // 1. Successful structured report generation
        String validJson = """
                {
                  "summary": "Claim describes emergency hospitalization requiring documentation check.",
                  "extractedInformation": { "facility": "Metro General Hospital", "amount": "$14,600.00" },
                  "inconsistencies": ["Verify invoice dates against admission record"],
                  "missingInformation": ["Itemized discharge summary"],
                  "investigationSteps": ["Request hospital itemized billing statement"],
                  "evidenceReferences": ["CLM-2026-00003"],
                  "uncertainties": ["Tesseract OCR unavailable for scanned attachments"]
                }
                """;
        when(aiModelProvider.generateInvestigationJson(anyString(), anyString()))
                .thenReturn(ProviderResult.ok(validJson));

        mockMvc.perform(post("/api/v1/claims/" + claimA + "/ai-investigation")
                        .with(csrf())
                        .cookie(officerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.usedRag").value(true))
                .andExpect(jsonPath("$.summary", containsString("emergency hospitalization")))
                .andExpect(jsonPath("$.disclaimer", containsString("advisory only")))
                .andExpect(jsonPath("$.similarClaims[0].similarityMethod").value("PGVECTOR_COSINE"));

        // 2. Malformed LLM output handled gracefully as FAILED (not 500)
        when(aiModelProvider.generateInvestigationJson(anyString(), anyString()))
                .thenReturn(ProviderResult.ok("{broken json"));

        mockMvc.perform(post("/api/v1/claims/" + claimA + "/ai-investigation")
                        .with(csrf())
                        .cookie(officerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.errorMessage", containsString("schema validation")));

        // 3. Unavailable Ollama handled gracefully as UNAVAILABLE (not 500)
        when(aiModelProvider.generateInvestigationJson(anyString(), anyString()))
                .thenReturn(ProviderResult.unavailable("Ollama is unavailable at http://localhost:11434."));

        mockMvc.perform(post("/api/v1/claims/" + claimA + "/ai-investigation")
                        .with(csrf())
                        .cookie(officerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNAVAILABLE"))
                .andExpect(jsonPath("$.errorMessage", containsString("unavailable")));

        // History contains all 3 persisted attempts
        mockMvc.perform(get("/api/v1/claims/" + claimA + "/ai-investigation/history")
                        .cookie(officerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(3)));
    }

    private String findClaimIdByStatus(Cookie session, String status) throws Exception {
        MvcResult res = mockMvc.perform(get("/api/v1/claims")
                        .param("status", status)
                        .cookie(session))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .get("content").get(0).get("id").asText();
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
