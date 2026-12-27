package com.claimwise.fraud.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class DocumentSignalExtractor {

    private static final Pattern INVOICE_PATTERN = Pattern.compile(
            "\\b(?:INV|INVOICE)[\\s#:_-]*([A-Z0-9][A-Z0-9\\-]{2,24})\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern AMOUNT_PATTERN = Pattern.compile(
            "\\$\\s*([0-9]{1,3}(?:,[0-9]{3})*(?:\\.[0-9]{1,2})?|[0-9]+(?:\\.[0-9]{1,2})?)"
    );

    private static final Pattern ISO_DATE_PATTERN = Pattern.compile("\\b(20[0-9]{2}-[01][0-9]-[0-3][0-9])\\b");

    public Set<String> extractInvoiceNumbers(String text) {
        Set<String> invoices = new LinkedHashSet<>();
        if (text == null || text.isBlank()) {
            return invoices;
        }
        Matcher matcher = INVOICE_PATTERN.matcher(text);
        while (matcher.find()) {
            String candidate = matcher.group(1).toUpperCase();
            if (candidate.matches(".*\\d.*")) {
                invoices.add(candidate);
            }
        }
        return invoices;
    }

    public Set<BigDecimal> extractDollarAmounts(String text) {
        Set<BigDecimal> amounts = new LinkedHashSet<>();
        if (text == null || text.isBlank()) {
            return amounts;
        }
        Matcher matcher = AMOUNT_PATTERN.matcher(text);
        while (matcher.find()) {
            try {
                BigDecimal value = new BigDecimal(matcher.group(1).replace(",", ""));
                if (value.compareTo(BigDecimal.ZERO) > 0) {
                    amounts.add(value);
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return amounts;
    }

    public Set<LocalDate> extractIsoDates(String text) {
        Set<LocalDate> dates = new LinkedHashSet<>();
        if (text == null || text.isBlank()) {
            return dates;
        }
        Matcher matcher = ISO_DATE_PATTERN.matcher(text);
        while (matcher.find()) {
            try {
                dates.add(LocalDate.parse(matcher.group(1)));
            } catch (DateTimeParseException ignored) {
            }
        }
        return dates;
    }
}
