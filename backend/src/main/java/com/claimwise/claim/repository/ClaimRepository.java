package com.claimwise.claim.repository;

import com.claimwise.claim.domain.Claim;
import com.claimwise.claim.domain.ClaimStatus;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ClaimRepository extends JpaRepository<Claim, UUID>, JpaSpecificationExecutor<Claim> {

    Optional<Claim> findByClaimNumber(String claimNumber);

    boolean existsByClaimNumber(String claimNumber);

    long countByCustomer_Id(UUID customerId);

    long countByCustomer_IdAndStatusIn(UUID customerId, Collection<ClaimStatus> statuses);

    long countByStatus(ClaimStatus status);

    long countByStatusIn(Collection<ClaimStatus> statuses);

    long countByAssignedOfficer_Id(UUID officerId);

    long countByAssignedOfficer_IdAndStatusIn(UUID officerId, Collection<ClaimStatus> statuses);

    long countByAssignedOfficerIsNullAndStatusNot(ClaimStatus status);

    long countByAssignedInvestigator_Id(UUID investigatorId);

    long countByAssignedInvestigator_IdAndStatus(UUID investigatorId, ClaimStatus status);
}
