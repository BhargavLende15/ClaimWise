package com.claimwise.analytics.web;

import com.claimwise.analytics.service.AnalyticsService;
import com.claimwise.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/analytics")
@Tag(name = "Analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'INVESTIGATOR', 'ADMIN')")
    @Operation(summary = "Platform-wide claim, payout, fraud risk, and workload analytics")
    public AnalyticsOverviewResponse overview() {
        return analyticsService.getOverview();
    }

    @GetMapping("/customer-summary")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Customer-scoped claim analytics summary")
    public CustomerAnalyticsResponse customerSummary(@AuthenticationPrincipal UserPrincipal principal) {
        return analyticsService.getCustomerSummary(principal.getId());
    }
}
