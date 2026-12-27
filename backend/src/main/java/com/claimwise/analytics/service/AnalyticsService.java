package com.claimwise.analytics.service;

import com.claimwise.analytics.web.AnalyticsOverviewResponse;
import com.claimwise.analytics.web.AnalyticsOverviewResponse.MonthlyTrend;
import com.claimwise.analytics.web.AnalyticsOverviewResponse.PolicyTypeMetric;
import com.claimwise.analytics.web.AnalyticsOverviewResponse.RiskCount;
import com.claimwise.analytics.web.AnalyticsOverviewResponse.StatusCount;
import com.claimwise.analytics.web.AnalyticsOverviewResponse.WorkloadMetric;
import com.claimwise.analytics.web.CustomerAnalyticsResponse;
import com.claimwise.claim.domain.Claim;
import com.claimwise.claim.domain.ClaimStatus;
import com.claimwise.claim.repository.ClaimRepository;
import com.claimwise.fraud.domain.FraudRiskAssessment;
import com.claimwise.fraud.domain.RiskLevel;
import com.claimwise.fraud.repository.FraudRiskAssessmentRepository;
import com.claimwise.identity.domain.RoleName;
import com.claimwise.identity.domain.User;
import com.claimwise.identity.repository.UserRepository;
import com.claimwise.policy.domain.PolicyType;
import com.claimwise.validation.domain.PolicyValidationResult;
import com.claimwise.validation.repository.PolicyValidationResultRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnalyticsService {

    private static final Set<ClaimStatus> OPEN_STATUSES = EnumSet.of(
            ClaimStatus.SUBMITTED,
            ClaimStatus.DOCUMENT_PROCESSING,
            ClaimStatus.UNDER_REVIEW,
            ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED,
            ClaimStatus.INVESTIGATION_REQUIRED
    );
    private static final Set<ClaimStatus> RESOLVED_STATUSES = EnumSet.of(
            ClaimStatus.APPROVED,
            ClaimStatus.REJECTED,
            ClaimStatus.SETTLED
    );

    private final ClaimRepository claimRepository;
    private final FraudRiskAssessmentRepository fraudRepository;
    private final PolicyValidationResultRepository validationRepository;
    private final UserRepository userRepository;

    public AnalyticsService(
            ClaimRepository claimRepository,
            FraudRiskAssessmentRepository fraudRepository,
            PolicyValidationResultRepository validationRepository,
            UserRepository userRepository
    ) {
        this.claimRepository = claimRepository;
        this.fraudRepository = fraudRepository;
        this.validationRepository = validationRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public AnalyticsOverviewResponse getOverview() {
        List<Claim> allClaims = claimRepository.findAll();

        long openCount = 0;
        long approvedOrSettled = 0;
        long rejected = 0;
        long unassigned = 0;
        BigDecimal totalClaimed = BigDecimal.ZERO;
        BigDecimal totalPotentialPayout = BigDecimal.ZERO;
        double processingHoursSum = 0.0;
        long processingSamples = 0;

        Map<ClaimStatus, Long> statusCounts = new EnumMap<>(ClaimStatus.class);
        Map<PolicyType, long[]> typeCounts = new EnumMap<>(PolicyType.class);
        Map<PolicyType, BigDecimal> typeAmounts = new EnumMap<>(PolicyType.class);
        Map<YearMonth, long[]> monthlyCounts = new TreeMap<>();
        Map<YearMonth, BigDecimal> monthlyAmounts = new TreeMap<>();

        for (Claim claim : allClaims) {
            ClaimStatus status = claim.getStatus();
            statusCounts.merge(status, 1L, Long::sum);

            if (OPEN_STATUSES.contains(status)) {
                openCount++;
            }
            if (status == ClaimStatus.APPROVED || status == ClaimStatus.SETTLED) {
                approvedOrSettled++;
            }
            if (status == ClaimStatus.REJECTED) {
                rejected++;
            }
            if (status != ClaimStatus.DRAFT && claim.getAssignedOfficer() == null) {
                unassigned++;
            }

            BigDecimal claimedAmt = claim.getClaimedAmount();
            totalClaimed = totalClaimed.add(claimedAmt);

            // Use persisted deterministic validation eligible amount when available; otherwise compute estimate after deductible & cap
            if (status != ClaimStatus.REJECTED && status != ClaimStatus.DRAFT) {
                Optional<PolicyValidationResult> latestVal = validationRepository
                        .findFirstByClaim_IdOrderByEvaluatedAtDesc(claim.getId());
                if (latestVal.isPresent()) {
                    totalPotentialPayout = totalPotentialPayout.add(latestVal.get().getEligibleAmount());
                } else {
                    BigDecimal afterDeductible = claimedAmt.subtract(claim.getPolicy().getDeductible()).max(BigDecimal.ZERO);
                    BigDecimal capped = afterDeductible.min(claim.getPolicy().getMaxClaimLimit()).min(claim.getPolicy().getCoverageAmount());
                    totalPotentialPayout = totalPotentialPayout.add(capped);
                }
            }

            if (RESOLVED_STATUSES.contains(status) && claim.getSubmittedAt() != null && claim.getUpdatedAt() != null) {
                long minutes = Math.max(0, Duration.between(claim.getSubmittedAt(), claim.getUpdatedAt()).toMinutes());
                processingHoursSum += minutes / 60.0;
                processingSamples++;
            }

            PolicyType type = claim.getPolicy().getPolicyType();
            typeCounts.computeIfAbsent(type, k -> new long[1])[0]++;
            typeAmounts.merge(type, claimedAmt, BigDecimal::add);

            YearMonth month = YearMonth.from(claim.getIncidentDate());
            monthlyCounts.computeIfAbsent(month, k -> new long[1])[0]++;
            monthlyAmounts.merge(month, claimedAmt, BigDecimal::add);
        }

        List<StatusCount> statusDistribution = statusCounts.entrySet().stream()
                .map(e -> new StatusCount(e.getKey(), e.getValue()))
                .toList();

        List<PolicyTypeMetric> policyTypeDistribution = typeCounts.entrySet().stream()
                .map(e -> new PolicyTypeMetric(
                        e.getKey(),
                        e.getValue()[0],
                        money(typeAmounts.getOrDefault(e.getKey(), BigDecimal.ZERO))
                ))
                .toList();

        List<MonthlyTrend> monthlyTrends = new ArrayList<>();
        for (Map.Entry<YearMonth, long[]> entry : monthlyCounts.entrySet()) {
            monthlyTrends.add(new MonthlyTrend(
                    entry.getKey().toString(),
                    entry.getValue()[0],
                    money(monthlyAmounts.getOrDefault(entry.getKey(), BigDecimal.ZERO))
            ));
        }

        // Fraud risk distribution (latest assessment per claim)
        List<FraudRiskAssessment> latestFraud = fraudRepository.findLatestPerClaim(PageRequest.of(0, 500));
        Map<RiskLevel, Long> riskCounts = new EnumMap<>(RiskLevel.class);
        for (RiskLevel level : RiskLevel.values()) {
            riskCounts.put(level, 0L);
        }
        for (FraudRiskAssessment assessment : latestFraud) {
            riskCounts.merge(assessment.getRiskLevel(), 1L, Long::sum);
        }
        List<RiskCount> fraudDistribution = riskCounts.entrySet().stream()
                .map(e -> new RiskCount(e.getKey(), e.getValue()))
                .toList();

        // Officer workload
        List<User> officers = userRepository.findByRole_NameAndEnabledTrueOrderByFirstNameAscLastNameAsc(RoleName.CLAIM_OFFICER);
        List<WorkloadMetric> workload = officers.stream()
                .map(officer -> new WorkloadMetric(
                        officer.getFirstName() + " " + officer.getLastName(),
                        claimRepository.countByAssignedOfficer_IdAndStatusIn(officer.getId(), OPEN_STATUSES),
                        claimRepository.countByAssignedOfficer_Id(officer.getId())
                ))
                .toList();

        Double avgHours = processingSamples > 0
                ? BigDecimal.valueOf(processingHoursSum / processingSamples).setScale(1, RoundingMode.HALF_UP).doubleValue()
                : null;

        return new AnalyticsOverviewResponse(
                allClaims.size(),
                openCount,
                approvedOrSettled,
                rejected,
                unassigned,
                money(totalClaimed),
                money(totalPotentialPayout),
                avgHours,
                statusDistribution,
                policyTypeDistribution,
                monthlyTrends,
                fraudDistribution,
                workload
        );
    }

    @Transactional(readOnly = true)
    public CustomerAnalyticsResponse getCustomerSummary(UUID customerId) {
        List<Claim> myClaims = claimRepository.findAll().stream()
                .filter(c -> c.getCustomer().getId().equals(customerId))
                .toList();

        long openCount = 0;
        long resolvedCount = 0;
        BigDecimal totalClaimed = BigDecimal.ZERO;
        Map<ClaimStatus, Long> statusCounts = new EnumMap<>(ClaimStatus.class);
        Map<PolicyType, long[]> typeCounts = new EnumMap<>(PolicyType.class);
        Map<PolicyType, BigDecimal> typeAmounts = new EnumMap<>(PolicyType.class);

        for (Claim claim : myClaims) {
            statusCounts.merge(claim.getStatus(), 1L, Long::sum);
            if (OPEN_STATUSES.contains(claim.getStatus())) {
                openCount++;
            }
            if (RESOLVED_STATUSES.contains(claim.getStatus())) {
                resolvedCount++;
            }
            totalClaimed = totalClaimed.add(claim.getClaimedAmount());
            PolicyType type = claim.getPolicy().getPolicyType();
            typeCounts.computeIfAbsent(type, k -> new long[1])[0]++;
            typeAmounts.merge(type, claim.getClaimedAmount(), BigDecimal::add);
        }

        List<StatusCount> statusDist = statusCounts.entrySet().stream()
                .map(e -> new StatusCount(e.getKey(), e.getValue()))
                .toList();
        List<PolicyTypeMetric> typeDist = typeCounts.entrySet().stream()
                .map(e -> new PolicyTypeMetric(
                        e.getKey(),
                        e.getValue()[0],
                        money(typeAmounts.getOrDefault(e.getKey(), BigDecimal.ZERO))
                ))
                .toList();

        return new CustomerAnalyticsResponse(
                myClaims.size(),
                openCount,
                resolvedCount,
                money(totalClaimed),
                statusDist,
                typeDist
        );
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
