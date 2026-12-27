package com.claimwise.validation.repository;

import com.claimwise.validation.domain.PolicyValidationResult;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PolicyValidationResultRepository extends JpaRepository<PolicyValidationResult, UUID> {

    Optional<PolicyValidationResult> findFirstByClaim_IdOrderByEvaluatedAtDesc(UUID claimId);

    List<PolicyValidationResult> findByClaim_IdOrderByEvaluatedAtDesc(UUID claimId);
}
