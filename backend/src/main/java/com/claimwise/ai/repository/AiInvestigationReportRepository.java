package com.claimwise.ai.repository;

import com.claimwise.ai.domain.AiInvestigationReport;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiInvestigationReportRepository extends JpaRepository<AiInvestigationReport, UUID> {

    Optional<AiInvestigationReport> findFirstByClaim_IdOrderByGeneratedAtDesc(UUID claimId);

    List<AiInvestigationReport> findByClaim_IdOrderByGeneratedAtDesc(UUID claimId);
}
