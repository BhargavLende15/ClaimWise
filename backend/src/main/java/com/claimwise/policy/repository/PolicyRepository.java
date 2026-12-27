package com.claimwise.policy.repository;

import com.claimwise.policy.domain.Policy;
import com.claimwise.policy.domain.PolicyStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface PolicyRepository extends JpaRepository<Policy, UUID>, JpaSpecificationExecutor<Policy> {

    Optional<Policy> findByPolicyNumber(String policyNumber);

    boolean existsByPolicyNumber(String policyNumber);

    long countByCustomer_Id(UUID customerId);

    long countByCustomer_IdAndStatus(UUID customerId, PolicyStatus status);

    long countByStatus(PolicyStatus status);
}
