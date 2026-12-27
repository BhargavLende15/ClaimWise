package com.claimwise.claim.repository;

import com.claimwise.claim.domain.ClaimNote;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClaimNoteRepository extends JpaRepository<ClaimNote, UUID> {

    List<ClaimNote> findByClaim_IdOrderByCreatedAtDesc(UUID claimId);

    List<ClaimNote> findByClaim_IdAndInternalOnlyFalseOrderByCreatedAtDesc(UUID claimId);
}
