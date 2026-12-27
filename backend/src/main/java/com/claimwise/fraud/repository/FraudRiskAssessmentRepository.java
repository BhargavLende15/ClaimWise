package com.claimwise.fraud.repository;

import com.claimwise.fraud.domain.FraudRiskAssessment;
import com.claimwise.fraud.domain.RiskLevel;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface FraudRiskAssessmentRepository extends JpaRepository<FraudRiskAssessment, UUID> {

    Optional<FraudRiskAssessment> findFirstByClaim_IdOrderByEvaluatedAtDesc(UUID claimId);

    List<FraudRiskAssessment> findByClaim_IdOrderByEvaluatedAtDesc(UUID claimId);

    long countByRiskLevel(RiskLevel riskLevel);

    @Query("""
            SELECT a
            FROM FraudRiskAssessment a
            WHERE a.evaluatedAt = (
                SELECT MAX(a2.evaluatedAt)
                FROM FraudRiskAssessment a2
                WHERE a2.claim.id = a.claim.id
            )
            ORDER BY a.riskScore DESC, a.evaluatedAt DESC
            """)
    List<FraudRiskAssessment> findLatestPerClaim(Pageable pageable);
}
