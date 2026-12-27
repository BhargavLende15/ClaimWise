package com.claimwise.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.claimwise.ai.service.AiOutputValidator;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class AiOutputValidatorTest {

    private final AiOutputValidator validator = new AiOutputValidator(new ObjectMapper());

    @Test
    void parsesValidAndCodeFencedJson() {
        String fenced = """
                ```json
                {
                  "summary": "Review invoice alignment with submitted amount.",
                  "extractedInformation": { "invoiceNumber": "INV-1001" },
                  "inconsistencies": ["Date gap of 12 days"],
                  "missingInformation": ["Police report"],
                  "investigationSteps": ["Verify repair shop receipt"],
                  "evidenceReferences": ["invoice.pdf"],
                  "uncertainties": ["Damage photos not yet uploaded"]
                }
                ```
                """;
        AiOutputValidator.ValidationOutcome outcome = validator.parseAndValidate(fenced);
        assertTrue(outcome.valid());
        assertEquals("INV-1001", outcome.output().extractedInformation().get("invoiceNumber"));
        assertEquals(1, outcome.output().inconsistencies().size());
        assertEquals(1, outcome.output().uncertainties().size());
    }

    @Test
    void rejectsMalformedOrIncompleteJson() {
        assertFalse(validator.parseAndValidate("not json at all").valid());
        assertFalse(validator.parseAndValidate("{\"inconsistencies\": []}").valid());
        assertFalse(validator.parseAndValidate("   ").valid());
    }
}
