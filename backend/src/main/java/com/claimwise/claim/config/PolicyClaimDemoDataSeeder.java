package com.claimwise.claim.config;

import com.claimwise.claim.domain.Claim;
import com.claimwise.claim.domain.ClaimStatus;
import com.claimwise.claim.domain.ClaimStatusHistory;
import com.claimwise.claim.repository.ClaimRepository;
import com.claimwise.claim.repository.ClaimStatusHistoryRepository;
import com.claimwise.identity.config.DemoDataSeeder;
import com.claimwise.identity.domain.User;
import com.claimwise.identity.repository.UserRepository;
import com.claimwise.policy.domain.Policy;
import com.claimwise.policy.domain.PolicyStatus;
import com.claimwise.policy.domain.PolicyType;
import com.claimwise.policy.repository.PolicyRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(2)
@Profile("!prod")
public class PolicyClaimDemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PolicyClaimDemoDataSeeder.class);

    private final UserRepository userRepository;
    private final PolicyRepository policyRepository;
    private final ClaimRepository claimRepository;
    private final ClaimStatusHistoryRepository historyRepository;

    public PolicyClaimDemoDataSeeder(
            UserRepository userRepository,
            PolicyRepository policyRepository,
            ClaimRepository claimRepository,
            ClaimStatusHistoryRepository historyRepository
    ) {
        this.userRepository = userRepository;
        this.policyRepository = policyRepository;
        this.claimRepository = claimRepository;
        this.historyRepository = historyRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        User customer = userRepository.findByEmail(DemoDataSeeder.CUSTOMER_EMAIL).orElse(null);
        User officer = userRepository.findByEmail(DemoDataSeeder.OFFICER_EMAIL).orElse(null);
        User investigator = userRepository.findByEmail(DemoDataSeeder.INVESTIGATOR_EMAIL).orElse(null);
        if (customer == null || officer == null || investigator == null) {
            return;
        }

        Policy autoPolicy = seedPolicy(
                "POL-AUTO-2026-1001",
                customer,
                PolicyType.AUTO,
                PolicyStatus.ACTIVE,
                "Comprehensive Auto Shield",
                "Covers collision damage, theft, vandalism, and weather-related vehicle repairs with roadside assistance.",
                new BigDecimal("50000.00"),
                new BigDecimal("500.00"),
                new BigDecimal("25000.00"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                List.of(
                        "Collision and rollover damage",
                        "Third-party bodily injury and property liability",
                        "Theft, fire, and severe weather damage",
                        "Windshield and glass replacement"
                ),
                List.of(
                        "Commercial rideshare use without endorsement",
                        "Intentional damage or racing activities",
                        "Normal wear and tear or mechanical breakdown",
                        "Driving under the influence"
                )
        );

        Policy healthPolicy = seedPolicy(
                "POL-HLTH-2026-2002",
                customer,
                PolicyType.HEALTH,
                PolicyStatus.ACTIVE,
                "Family Health Plus",
                "Comprehensive inpatient, emergency room, surgical, and diagnostic coverage for policyholders.",
                new BigDecimal("100000.00"),
                new BigDecimal("1000.00"),
                new BigDecimal("50000.00"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                List.of(
                        "Emergency room visits and ambulance transport",
                        "Inpatient hospitalization and surgical procedures",
                        "Prescription medications during covered care",
                        "Diagnostic imaging and lab tests"
                ),
                List.of(
                        "Elective cosmetic procedures",
                        "Experimental or non-approved therapies",
                        "Dental implants not caused by accidental injury"
                )
        );

        Policy homePolicy = seedPolicy(
                "POL-HOME-2026-3003",
                customer,
                PolicyType.HOME,
                PolicyStatus.ACTIVE,
                "Home Protect Standard",
                "Protects residential structure and personal belongings against fire, burst pipes, theft, and storms.",
                new BigDecimal("250000.00"),
                new BigDecimal("1500.00"),
                new BigDecimal("100000.00"),
                LocalDate.of(2026, 3, 1),
                LocalDate.of(2027, 2, 28),
                List.of(
                        "Fire, smoke, and lightning damage",
                        "Sudden accidental water discharge from burst pipes",
                        "Windstorm and hail structural damage",
                        "Theft of insured personal contents"
                ),
                List.of(
                        "Flooding from rising external water bodies",
                        "Earthquake or earth movement without rider",
                        "Neglect, mold from gradual leaks, or pest infestation"
                )
        );

        seedPolicy(
                "POL-TRVL-2025-4004",
                customer,
                PolicyType.TRAVEL,
                PolicyStatus.EXPIRED,
                "Global Travel Assist",
                "Short-term international travel protection covering trip cancellation, baggage delay, and medical emergencies.",
                new BigDecimal("20000.00"),
                new BigDecimal("250.00"),
                new BigDecimal("10000.00"),
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 12, 31),
                List.of(
                        "Emergency medical evacuation abroad",
                        "Trip cancellation due to covered illness",
                        "Lost or delayed checked baggage"
                ),
                List.of(
                        "Cancellation due to change of mind",
                        "Pre-existing conditions outside waiver window"
                )
        );

        seedDraftClaim(
                "CLM-2026-00001",
                autoPolicy,
                customer,
                "Parking lot door dent and paint scratch",
                "Minor side panel dent discovered after parking at Central Mall. Gathering repair estimate before submitting.",
                LocalDate.of(2026, 12, 20),
                "Central Mall North Garage, Level 2",
                new BigDecimal("850.00")
        );

        seedSubmittedClaim(
                "CLM-2026-00002",
                autoPolicy,
                customer,
                "Rear bumper collision at intersection",
                "Stopped at a red light when another vehicle failed to brake in wet conditions, damaging the rear bumper and trunk latch.",
                LocalDate.of(2026, 12, 18),
                "Oak Ave & 5th Street",
                new BigDecimal("4200.00")
        );

        seedUnderReviewClaim(
                "CLM-2026-00003",
                healthPolicy,
                customer,
                officer,
                "Emergency hospitalization for acute appendicitis",
                "Admitted through ER for emergency laparoscopic appendectomy with a two-day inpatient stay and follow-up imaging.",
                LocalDate.of(2026, 12, 10),
                "Metro General Hospital",
                new BigDecimal("14600.00")
        );

        seedInvestigationClaim(
                "CLM-2026-00004",
                homePolicy,
                customer,
                officer,
                investigator,
                "Kitchen pipe burst and flooring damage",
                "Reported sudden rupture beneath kitchen sink resulting in water damage to hardwood flooring and lower cabinets.",
                LocalDate.of(2026, 12, 5),
                "742 Evergreen Terrace",
                new BigDecimal("18900.00")
        );

        log.info("Demo policy and claim data is ready for local development");
    }

    private Policy seedPolicy(
            String policyNumber,
            User customer,
            PolicyType type,
            PolicyStatus status,
            String planName,
            String description,
            BigDecimal coverage,
            BigDecimal deductible,
            BigDecimal maxLimit,
            LocalDate from,
            LocalDate until,
            List<String> coverages,
            List<String> exclusions
    ) {
        return policyRepository.findByPolicyNumber(policyNumber)
                .orElseGet(() -> policyRepository.save(new Policy(
                        policyNumber,
                        customer,
                        type,
                        status,
                        planName,
                        description,
                        coverage,
                        deductible,
                        maxLimit,
                        from,
                        until,
                        coverages,
                        exclusions
                )));
    }

    private void seedDraftClaim(
            String claimNumber,
            Policy policy,
            User customer,
            String title,
            String description,
            LocalDate incidentDate,
            String location,
            BigDecimal amount
    ) {
        if (claimRepository.existsByClaimNumber(claimNumber)) {
            return;
        }
        Claim claim = claimRepository.save(new Claim(claimNumber, policy, customer, ClaimStatus.DRAFT, title, description, incidentDate, location, amount));
        historyRepository.save(new ClaimStatusHistory(claim, null, ClaimStatus.DRAFT, customer, "Claim saved as draft."));
    }

    private void seedSubmittedClaim(
            String claimNumber,
            Policy policy,
            User customer,
            String title,
            String description,
            LocalDate incidentDate,
            String location,
            BigDecimal amount
    ) {
        if (claimRepository.existsByClaimNumber(claimNumber)) {
            return;
        }
        Claim claim = claimRepository.save(new Claim(claimNumber, policy, customer, ClaimStatus.SUBMITTED, title, description, incidentDate, location, amount));
        historyRepository.save(new ClaimStatusHistory(claim, null, ClaimStatus.SUBMITTED, customer, "Claim submitted by policyholder."));
    }

    private void seedUnderReviewClaim(
            String claimNumber,
            Policy policy,
            User customer,
            User officer,
            String title,
            String description,
            LocalDate incidentDate,
            String location,
            BigDecimal amount
    ) {
        if (claimRepository.existsByClaimNumber(claimNumber)) {
            return;
        }
        Claim claim = new Claim(claimNumber, policy, customer, ClaimStatus.SUBMITTED, title, description, incidentDate, location, amount);
        claim.assignOfficer(officer);
        claim = claimRepository.save(claim);
        historyRepository.save(new ClaimStatusHistory(claim, null, ClaimStatus.SUBMITTED, customer, "Claim submitted by policyholder."));
        historyRepository.save(new ClaimStatusHistory(claim, ClaimStatus.SUBMITTED, ClaimStatus.SUBMITTED, officer, "Assigned to claim officer " + officer.getFirstName() + " " + officer.getLastName() + "."));
        claim.transitionTo(ClaimStatus.DOCUMENT_PROCESSING);
        historyRepository.save(new ClaimStatusHistory(claim, ClaimStatus.SUBMITTED, ClaimStatus.DOCUMENT_PROCESSING, officer, "Initial intake completed; queued for document review."));
        claim.transitionTo(ClaimStatus.UNDER_REVIEW);
        historyRepository.save(new ClaimStatusHistory(claim, ClaimStatus.DOCUMENT_PROCESSING, ClaimStatus.UNDER_REVIEW, officer, "Documents received and claim is under active review."));
        claimRepository.save(claim);
    }

    private void seedInvestigationClaim(
            String claimNumber,
            Policy policy,
            User customer,
            User officer,
            User investigator,
            String title,
            String description,
            LocalDate incidentDate,
            String location,
            BigDecimal amount
    ) {
        if (claimRepository.existsByClaimNumber(claimNumber)) {
            return;
        }
        Claim claim = new Claim(claimNumber, policy, customer, ClaimStatus.SUBMITTED, title, description, incidentDate, location, amount);
        claim.assignOfficer(officer);
        claim.assignInvestigator(investigator);
        claim = claimRepository.save(claim);
        historyRepository.save(new ClaimStatusHistory(claim, null, ClaimStatus.SUBMITTED, customer, "Claim submitted by policyholder."));
        claim.transitionTo(ClaimStatus.DOCUMENT_PROCESSING);
        historyRepository.save(new ClaimStatusHistory(claim, ClaimStatus.SUBMITTED, ClaimStatus.DOCUMENT_PROCESSING, officer, "Intake verified."));
        claim.transitionTo(ClaimStatus.UNDER_REVIEW);
        historyRepository.save(new ClaimStatusHistory(claim, ClaimStatus.DOCUMENT_PROCESSING, ClaimStatus.UNDER_REVIEW, officer, "Reviewing repair scope and timeline."));
        claim.transitionTo(ClaimStatus.INVESTIGATION_REQUIRED);
        historyRepository.save(new ClaimStatusHistory(claim, ClaimStatus.UNDER_REVIEW, ClaimStatus.INVESTIGATION_REQUIRED, officer, "Escalated to verify sudden pipe rupture vs gradual leakage exclusion."));
        claimRepository.save(claim);
    }
}
