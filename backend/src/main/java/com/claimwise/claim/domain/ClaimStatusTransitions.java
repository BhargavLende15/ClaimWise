package com.claimwise.claim.domain;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class ClaimStatusTransitions {

    private static final Map<ClaimStatus, List<ClaimStatus>> ALLOWED = buildMap();

    private ClaimStatusTransitions() {
    }

    private static Map<ClaimStatus, List<ClaimStatus>> buildMap() {
        Map<ClaimStatus, List<ClaimStatus>> map = new EnumMap<>(ClaimStatus.class);
        map.put(ClaimStatus.DRAFT, List.of(ClaimStatus.SUBMITTED));
        map.put(ClaimStatus.SUBMITTED, List.of(ClaimStatus.DOCUMENT_PROCESSING));
        map.put(ClaimStatus.DOCUMENT_PROCESSING, List.of(ClaimStatus.UNDER_REVIEW));
        map.put(ClaimStatus.UNDER_REVIEW, List.of(
                ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED,
                ClaimStatus.INVESTIGATION_REQUIRED,
                ClaimStatus.APPROVED,
                ClaimStatus.REJECTED
        ));
        map.put(ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED, List.of(
                ClaimStatus.SUBMITTED,
                ClaimStatus.DOCUMENT_PROCESSING,
                ClaimStatus.UNDER_REVIEW
        ));
        map.put(ClaimStatus.INVESTIGATION_REQUIRED, List.of(
                ClaimStatus.UNDER_REVIEW,
                ClaimStatus.APPROVED,
                ClaimStatus.REJECTED
        ));
        map.put(ClaimStatus.APPROVED, List.of(ClaimStatus.SETTLED));
        map.put(ClaimStatus.REJECTED, List.of());
        map.put(ClaimStatus.SETTLED, List.of());
        return Map.copyOf(map);
    }

    public static boolean isAllowed(ClaimStatus from, ClaimStatus to) {
        return from != null && to != null && ALLOWED.getOrDefault(from, List.of()).contains(to);
    }

    public static List<ClaimStatus> allowedFrom(ClaimStatus from) {
        return from == null ? List.of() : ALLOWED.getOrDefault(from, List.of());
    }
}
