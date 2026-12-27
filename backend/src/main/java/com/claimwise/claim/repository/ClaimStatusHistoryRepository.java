package com.claimwise.claim.repository;

import com.claimwise.claim.domain.ClaimStatusHistory;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClaimStatusHistoryRepository extends JpaRepository<ClaimStatusHistory, UUID> {

    List<ClaimStatusHistory> findByClaim_IdOrderByChangedAtAsc(UUID claimId);
}
