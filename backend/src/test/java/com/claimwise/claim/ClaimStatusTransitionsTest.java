package com.claimwise.claim;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.claimwise.claim.domain.ClaimStatus;
import com.claimwise.claim.domain.ClaimStatusTransitions;
import org.junit.jupiter.api.Test;

class ClaimStatusTransitionsTest {

    @Test
    void allowsExpectedForwardAndReviewTransitions() {
        assertTrue(ClaimStatusTransitions.isAllowed(ClaimStatus.DRAFT, ClaimStatus.SUBMITTED));
        assertTrue(ClaimStatusTransitions.isAllowed(ClaimStatus.SUBMITTED, ClaimStatus.DOCUMENT_PROCESSING));
        assertTrue(ClaimStatusTransitions.isAllowed(ClaimStatus.DOCUMENT_PROCESSING, ClaimStatus.UNDER_REVIEW));
        assertTrue(ClaimStatusTransitions.isAllowed(ClaimStatus.UNDER_REVIEW, ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED));
        assertTrue(ClaimStatusTransitions.isAllowed(ClaimStatus.UNDER_REVIEW, ClaimStatus.INVESTIGATION_REQUIRED));
        assertTrue(ClaimStatusTransitions.isAllowed(ClaimStatus.UNDER_REVIEW, ClaimStatus.APPROVED));
        assertTrue(ClaimStatusTransitions.isAllowed(ClaimStatus.UNDER_REVIEW, ClaimStatus.REJECTED));
        assertTrue(ClaimStatusTransitions.isAllowed(ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED, ClaimStatus.SUBMITTED));
        assertTrue(ClaimStatusTransitions.isAllowed(ClaimStatus.INVESTIGATION_REQUIRED, ClaimStatus.UNDER_REVIEW));
        assertTrue(ClaimStatusTransitions.isAllowed(ClaimStatus.APPROVED, ClaimStatus.SETTLED));
    }

    @Test
    void blocksArbitraryAndTerminalTransitions() {
        assertFalse(ClaimStatusTransitions.isAllowed(ClaimStatus.DRAFT, ClaimStatus.APPROVED));
        assertFalse(ClaimStatusTransitions.isAllowed(ClaimStatus.DRAFT, ClaimStatus.UNDER_REVIEW));
        assertFalse(ClaimStatusTransitions.isAllowed(ClaimStatus.SUBMITTED, ClaimStatus.APPROVED));
        assertFalse(ClaimStatusTransitions.isAllowed(ClaimStatus.SUBMITTED, ClaimStatus.SETTLED));
        assertFalse(ClaimStatusTransitions.isAllowed(ClaimStatus.DOCUMENT_PROCESSING, ClaimStatus.REJECTED));
        assertFalse(ClaimStatusTransitions.isAllowed(ClaimStatus.REJECTED, ClaimStatus.UNDER_REVIEW));
        assertFalse(ClaimStatusTransitions.isAllowed(ClaimStatus.SETTLED, ClaimStatus.UNDER_REVIEW));
        assertFalse(ClaimStatusTransitions.isAllowed(ClaimStatus.APPROVED, ClaimStatus.REJECTED));
        assertTrue(ClaimStatusTransitions.allowedFrom(ClaimStatus.REJECTED).isEmpty());
        assertTrue(ClaimStatusTransitions.allowedFrom(ClaimStatus.SETTLED).isEmpty());
    }
}
