package com.claimwise.document;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.claimwise.identity.config.DemoDataSeeder;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DocumentIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void uploadPdfExtractsTextAndStreamsSafely() throws Exception {
        Cookie customerSession = login(DemoDataSeeder.CUSTOMER_EMAIL);
        Cookie otherCustomerSession = registerCustomer("doc.other." + System.nanoTime() + "@example.com");

        // Grab customer's draft claim ID
        String draftClaimId = findClaimIdByStatus(customerSession, "DRAFT");
        byte[] pdfBytes = createSamplePdf("Invoice #INV-2026-8841 Total Due: $1,250.00");

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "repair-invoice.pdf",
                "application/pdf",
                pdfBytes
        );

        MvcResult uploadRes = mockMvc.perform(multipart("/api/v1/claims/" + draftClaimId + "/documents")
                        .file(file)
                        .param("documentType", "INVOICE")
                        .with(csrf())
                        .cookie(customerSession))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.documentType").value("INVOICE"))
                .andExpect(jsonPath("$.contentType").value("application/pdf"))
                .andExpect(jsonPath("$.processingStatus").value("COMPLETED"))
                .andExpect(jsonPath("$.extractionMethod").value("PDFBOX"))
                .andExpect(jsonPath("$.pageCount").value(1))
                .andExpect(jsonPath("$.extractedText", containsString("INV-2026-8841")))
                .andReturn();

        JsonNode docNode = objectMapper.readTree(uploadRes.getResponse().getContentAsString());
        String documentId = docNode.get("id").asText();
        assertEquals(64, docNode.get("sha256Hash").asText().length());

        // List documents for claim
        mockMvc.perform(get("/api/v1/claims/" + draftClaimId + "/documents").cookie(customerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // Content stream includes nosniff header
        mockMvc.perform(get("/api/v1/claims/" + draftClaimId + "/documents/" + documentId + "/content")
                        .cookie(customerSession))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "application/pdf"));

        // Another customer cannot access or upload to this claim
        mockMvc.perform(get("/api/v1/claims/" + draftClaimId + "/documents").cookie(otherCustomerSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(multipart("/api/v1/claims/" + draftClaimId + "/documents")
                        .file(file)
                        .with(csrf())
                        .cookie(otherCustomerSession))
                .andExpect(status().isForbidden());

        // Reprocess succeeds
        mockMvc.perform(post("/api/v1/claims/" + draftClaimId + "/documents/" + documentId + "/reprocess")
                        .with(csrf())
                        .cookie(customerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processingStatus").value("COMPLETED"));

        // Owner can delete from DRAFT claim
        mockMvc.perform(delete("/api/v1/claims/" + draftClaimId + "/documents/" + documentId)
                        .with(csrf())
                        .cookie(customerSession))
                .andExpect(status().isNoContent());
    }

    @Test
    void rejectsSpoofedExtensionAndHandlesImageOcrGracefully() throws Exception {
        Cookie officerSession = login(DemoDataSeeder.OFFICER_EMAIL);
        String submittedClaimId = findClaimIdByStatus(officerSession, "UNDER_REVIEW");

        // Spoofed file claiming to be PDF
        MockMultipartFile spoofed = new MockMultipartFile(
                "file",
                "malware.pdf",
                "application/pdf",
                "This is plain text pretending to be a PDF file".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/v1/claims/" + submittedClaimId + "/documents")
                        .file(spoofed)
                        .param("documentType", "OTHER")
                        .with(csrf())
                        .cookie(officerSession))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Unsupported file type")));

        // Real PNG image: either OCR completes (if Tesseract installed) or fails gracefully with message
        BufferedImage img = new BufferedImage(120, 40, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        MockMultipartFile pngFile = new MockMultipartFile(
                "file",
                "damage-photo.png",
                "image/png",
                baos.toByteArray()
        );
        MvcResult imgRes = mockMvc.perform(multipart("/api/v1/claims/" + submittedClaimId + "/documents")
                        .file(pngFile)
                        .param("documentType", "PHOTO_EVIDENCE")
                        .with(csrf())
                        .cookie(officerSession))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contentType").value("image/png"))
                .andExpect(jsonPath("$.extractionMethod").value("TESSERACT_OCR"))
                .andReturn();

        JsonNode imgNode = objectMapper.readTree(imgRes.getResponse().getContentAsString());
        assertNotNull(imgNode.get("processingStatus").asText());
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

    private Cookie registerCustomer(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterBody("Sam", "Smith", email, DemoDataSeeder.PASSWORD))))
                .andExpect(status().isCreated())
                .andReturn();
        return result.getResponse().getCookie("claimwise_access");
    }

    private record LoginBody(String email, String password) {
    }

    private record RegisterBody(String firstName, String lastName, String email, String password) {
    }
}
