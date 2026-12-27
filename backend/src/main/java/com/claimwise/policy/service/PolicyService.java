package com.claimwise.policy.service;

import com.claimwise.identity.domain.RoleName;
import com.claimwise.identity.domain.User;
import com.claimwise.identity.repository.UserRepository;
import com.claimwise.policy.domain.Policy;
import com.claimwise.policy.domain.PolicyStatus;
import com.claimwise.policy.domain.PolicyType;
import com.claimwise.policy.repository.PolicyRepository;
import com.claimwise.policy.web.CreatePolicyRequest;
import com.claimwise.policy.web.PolicyResponse;
import com.claimwise.policy.web.PolicySummaryResponse;
import com.claimwise.security.UserPrincipal;
import com.claimwise.shared.exception.ApiException;
import com.claimwise.shared.web.PageResponse;
import jakarta.persistence.criteria.Predicate;
import java.security.SecureRandom;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class PolicyService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final PolicyRepository policyRepository;
    private final UserRepository userRepository;

    public PolicyService(PolicyRepository policyRepository, UserRepository userRepository) {
        this.policyRepository = policyRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public PolicyResponse create(CreatePolicyRequest request) {
        if (request.effectiveUntil().isBefore(request.effectiveFrom())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Effective end date cannot be before start date.");
        }
        if (request.maxClaimLimit().compareTo(request.coverageAmount()) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Maximum claim limit cannot exceed coverage amount.");
        }
        User customer = userRepository.findById(request.customerId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Customer account not found."));
        if (customer.getRole().getName() != RoleName.CUSTOMER) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Policies can only be issued to customer accounts.");
        }

        List<String> coverages = sanitizeList(request.coverages());
        if (coverages.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "At least one coverage item is required.");
        }
        List<String> exclusions = request.exclusions() == null ? List.of() : sanitizeList(request.exclusions());

        Policy policy = new Policy(
                generatePolicyNumber(request.policyType()),
                customer,
                request.policyType(),
                PolicyStatus.ACTIVE,
                request.planName().trim(),
                request.description().trim(),
                request.coverageAmount(),
                request.deductible(),
                request.maxClaimLimit(),
                request.effectiveFrom(),
                request.effectiveUntil(),
                coverages,
                exclusions
        );
        return PolicyResponse.from(policyRepository.save(policy));
    }

    @Transactional(readOnly = true)
    public PageResponse<PolicySummaryResponse> list(
            UserPrincipal principal,
            PolicyType policyType,
            PolicyStatus status,
            String search,
            Pageable pageable
    ) {
        UUID customerScope = "CUSTOMER".equals(principal.getRole()) ? principal.getId() : null;
        Specification<Policy> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (customerScope != null) {
                predicates.add(cb.equal(root.get("customer").get("id"), customerScope));
            }
            if (policyType != null) {
                predicates.add(cb.equal(root.get("policyType"), policyType));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (StringUtils.hasText(search)) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("policyNumber")), pattern),
                        cb.like(cb.lower(root.get("planName")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        Page<PolicySummaryResponse> page = policyRepository.findAll(spec, pageable).map(PolicySummaryResponse::from);
        return PageResponse.from(page);
    }

    @Transactional(readOnly = true)
    public PolicyResponse getById(UUID id, UserPrincipal principal) {
        Policy policy = findOrThrow(id);
        if ("CUSTOMER".equals(principal.getRole()) && !policy.getCustomer().getId().equals(principal.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You do not have access to this policy.");
        }
        return PolicyResponse.from(policy);
    }

    @Transactional
    public PolicyResponse updateStatus(UUID id, PolicyStatus status) {
        Policy policy = findOrThrow(id);
        policy.updateStatus(status);
        return PolicyResponse.from(policyRepository.save(policy));
    }

    @Transactional(readOnly = true)
    public Policy findOrThrow(UUID id) {
        return policyRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Policy not found."));
    }

    private List<String> sanitizeList(List<String> raw) {
        return raw.stream()
                .map(String::trim)
                .filter(StringUtils::hasText)
                .toList();
    }

    private String generatePolicyNumber(PolicyType type) {
        String code = switch (type) {
            case AUTO -> "AUTO";
            case HEALTH -> "HLTH";
            case HOME -> "HOME";
            case TRAVEL -> "TRVL";
            case LIFE -> "LIFE";
        };
        int year = Year.now().getValue();
        for (int attempt = 0; attempt < 10; attempt++) {
            String candidate = "POL-%s-%d-%04d".formatted(code, year, RANDOM.nextInt(10_000));
            if (!policyRepository.existsByPolicyNumber(candidate)) {
                return candidate;
            }
        }
        return "POL-%s-%d-%s".formatted(code, year, UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT));
    }
}
