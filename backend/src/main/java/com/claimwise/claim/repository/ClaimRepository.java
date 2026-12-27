package com.claimwise.claim.repository;

import com.claimwise.claim.domain.Claim;
import com.claimwise.claim.domain.ClaimStatus;
import com.claimwise.policy.domain.PolicyType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    List<Claim> findByCustomer_IdAndIdNotAndStatusNotAndIncidentDateBetween(
            UUID customerId,
            UUID excludedClaimId,
            ClaimStatus excludedStatus,
            LocalDate startDate,
            LocalDate endDate
    );

    @Query("""
            SELECT AVG(c.claimedAmount)
            FROM Claim c
            WHERE c.policy.policyType = :policyType
              AND c.id <> :excludedClaimId
              AND c.status <> :excludedStatus
            """)
    Double averageClaimedAmountByPolicyTypeExcluding(
            @Param("policyType") PolicyType policyType,
            @Param("excludedClaimId") UUID excludedClaimId,
            @Param("excludedStatus") ClaimStatus excludedStatus
    );

    @Query("""
            SELECT COUNT(c)
            FROM Claim c
            WHERE c.policy.policyType = :policyType
              AND c.id <> :excludedClaimId
              AND c.status <> :excludedStatus
            """)
    long countByPolicyTypeExcluding(
            @Param("policyType") PolicyType policyType,
            @Param("excludedClaimId") UUID excludedClaimId,
            @Param("excludedStatus") ClaimStatus excludedStatus
    );
}
