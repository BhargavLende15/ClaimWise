package com.claimwise.fraud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.claimwise.fraud.service.DocumentSignalExtractor;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DocumentSignalExtractorTest {

    private final DocumentSignalExtractor extractor = new DocumentSignalExtractor();

    @Test
    void extractsInvoicesAmountsAndIsoDates() {
        String text = "Invoice #INV-2026-8841 dated 2026-11-15. Subtotal $1,200.50. Total Due: $1,450.00";

        Set<String> invoices = extractor.extractInvoiceNumbers(text);
        Set<BigDecimal> amounts = extractor.extractDollarAmounts(text);
        Set<LocalDate> dates = extractor.extractIsoDates(text);

        assertTrue(invoices.contains("INV-2026-8841") || invoices.contains("2026-8841"));
        assertTrue(amounts.contains(new BigDecimal("1450.00")));
        assertEquals(Set.of(LocalDate.of(2026, 11, 15)), dates);
    }
}
