package com.claimwise.fraud;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.claimwise.identity.config.DemoDataSeeder;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.io.ByteArrayOutputStream;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ValidationAndFraudIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void detectsDuplicateDocumentAndInvoiceAndEnforcesRbac() throws Exception {
        Cookie officerSession = login(DemoDataSeeder.OFFICER_EMAIL);
        Cookie customerSession = login(DemoDataSeeder.CUSTOMER_EMAIL);

        String claimA = findClaimIdByStatus(officerSession, "UNDER_REVIEW");
        String claimB = findClaimIdByStatus(officerSession, "INVESTIGATION_REQUIRED");

        // Run policy validation on claim A
        mockMvc.perform(post("/api/v1/claims/" + claimA + "/validation")
                        .with(csrf())
                        .cookie(officerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallStatus").isString())
                .andExpect(jsonPath("$.eligibleAmount").isNumber())
                .andExpect(jsonPath("$.checks.length()", greaterThanOrEqualTo(7)));

        // Customer cannot trigger validation or access fraud assessments/dashboard
        mockMvc.perform(post("/api/v1/claims/" + claimA + "/validation")
                        .with(csrf())
                        .cookie(customerSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/claims/" + claimA + "/fraud-assessment")
                        .cookie(customerSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/fraud/dashboard")
                        .cookie(customerSession))
                .andExpect(status().isForbidden());

        // Upload the exact same invoice PDF to two separate claims
        byte[] pdfBytes = createSamplePdf("Invoice #INV-DUP-9921 Total: $14,600.00");
        MockMultipartFile file = new MockMultipartFile("file", "dup-invoice.pdf", "application/pdf", pdfBytes);

        mockMvc.perform(multipart("/api/v1/claims/" + claimA + "/documents")
                        .file(file)
                        .param("documentType", "INVOICE")
                        .with(csrf())
                        .cookie(officerSession))
                .andExpect(status().isCreated());

        mockMvc.perform(multipart("/api/v1/claims/" + claimB + "/documents")
                        .file(file)
                        .param("documentType", "INVOICE")
                        .with(csrf())
                        .cookie(officerSession))
                .andExpect(status().isCreated());

        // Fraud assessment on claim B detects duplicate file hash AND duplicate invoice number
        mockMvc.perform(post("/api/v1/claims/" + claimB + "/fraud-assessment")
                        .with(csrf())
                        .cookie(officerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.riskLevel").value("HIGH"))
                .andExpect(jsonPath("$.riskScore", greaterThanOrEqualTo(60)))
                .andExpect(jsonPath("$.disclaimer", containsString("not constitute proof")))
                .andExpect(jsonPath("$.indicators[*].indicatorCode", hasItem("DUPLICATE_DOCUMENT_HASH")))
                .andExpect(jsonPath("$.indicators[*].indicatorCode", hasItem("DUPLICATE_INVOICE_NUMBER")));

        // History persists the assessment
        mockMvc.perform(get("/api/v1/claims/" + claimB + "/fraud-assessment/history")
                        .cookie(officerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(1)));

        // Fraud dashboard aggregates persisted assessments
        mockMvc.perform(get("/api/v1/fraud/dashboard")
                        .cookie(officerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAssessedClaims", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.highRiskCount", greaterThanOrEqualTo(1)));
    }

    private byte[] createSamplePdf(String text) throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(doc, page)) {
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                stream.newLineAtOffset(50, 700);
                stream.showText(text);
                stream.endText();
            }
            doc.save(out);
            return out.toByteArray();
        }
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
}
