package com.claimwise.ai.service;

import com.claimwise.ai.service.AiModelProvider.StructuredInvestigationOutput;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class AiOutputValidator {

    private static final int MAX_LIST_ITEMS = 12;
    private static final int MAX_SUMMARY_LENGTH = 2500;
    private static final int MAX_ITEM_LENGTH = 600;

    private final ObjectMapper objectMapper;

    public AiOutputValidator(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public ValidationOutcome parseAndValidate(String rawOutput) {
        if (rawOutput == null || rawOutput.isBlank()) {
            return ValidationOutcome.invalid("Model returned empty output.");
        }
        String cleaned = stripCodeFences(rawOutput.trim());
        JsonNode root;
        try {
            root = objectMapper.readTree(cleaned);
        } catch (Exception ex) {
            return ValidationOutcome.invalid("Model output was not valid JSON.");
        }
        if (!root.isObject()) {
            return ValidationOutcome.invalid("Model output must be a JSON object.");
        }

        String summary = root.path("summary").asText("").trim();
        if (summary.isEmpty()) {
            return ValidationOutcome.invalid("Model output is missing required 'summary' field.");
        }
        summary = truncate(summary, MAX_SUMMARY_LENGTH);

        Map<String, String> extracted = readStringMap(root.path("extractedInformation"));
        List<String> inconsistencies = readStringList(root.path("inconsistencies"));
        List<String> missingInfo = readStringList(root.path("missingInformation"));
        List<String> steps = readStringList(root.path("investigationSteps"));
        List<String> evidence = readStringList(root.path("evidenceReferences"));
        List<String> uncertainties = readStringList(root.path("uncertainties"));

        return ValidationOutcome.valid(new StructuredInvestigationOutput(
                summary,
                extracted,
                inconsistencies,
                missingInfo,
                steps,
                evidence,
                uncertainties
        ));
    }

    private String stripCodeFences(String text) {
        if (text.startsWith("```")) {
            int firstNewline = text.indexOf('\n');
            int lastFence = text.lastIndexOf("```");
            if (firstNewline > 0 && lastFence > firstNewline) {
                return text.substring(firstNewline + 1, lastFence).trim();
            }
        }
        return text;
    }

    private Map<String, String> readStringMap(JsonNode node) {
        Map<String, String> map = new LinkedHashMap<>();
        if (!node.isObject()) {
            return map;
        }
        Iterator<Map.Entry<String, JsonNode>> fields = node.fields();
        int count = 0;
        while (fields.hasNext() && count < MAX_LIST_ITEMS) {
            Map.Entry<String, JsonNode> entry = fields.next();
            String key = truncate(entry.getKey().trim(), 80);
            String val = truncate(entry.getValue().asText("").trim(), 300);
            if (!key.isEmpty() && !val.isEmpty()) {
                map.put(key, val);
                count++;
            }
        }
        return map;
    }

    private List<String> readStringList(JsonNode node) {
        List<String> items = new ArrayList<>();
        if (!node.isArray()) {
            return items;
        }
        for (JsonNode elem : node) {
            if (items.size() >= MAX_LIST_ITEMS) {
                break;
            }
            String text = truncate(elem.asText("").trim(), MAX_ITEM_LENGTH);
            if (!text.isEmpty()) {
                items.add(text);
            }
        }
        return items;
    }

    private static String truncate(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    public record ValidationOutcome(boolean valid, StructuredInvestigationOutput output, String errorMessage) {
        public static ValidationOutcome valid(StructuredInvestigationOutput output) {
            return new ValidationOutcome(true, output, null);
        }

        public static ValidationOutcome invalid(String errorMessage) {
            return new ValidationOutcome(false, null, errorMessage);
        }
    }
}
