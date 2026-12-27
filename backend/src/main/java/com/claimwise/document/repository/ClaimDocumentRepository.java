package com.claimwise.document.repository;

import com.claimwise.document.domain.ClaimDocument;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClaimDocumentRepository extends JpaRepository<ClaimDocument, UUID> {

    List<ClaimDocument> findByClaim_IdOrderByCreatedAtDesc(UUID claimId);

    Optional<ClaimDocument> findByIdAndClaim_Id(UUID id, UUID claimId);

    List<ClaimDocument> findBySha256HashAndClaim_IdNot(String sha256Hash, UUID claimId);

    List<ClaimDocument> findByClaim_IdNotAndExtractedTextIsNotNull(UUID claimId);

    long countByClaim_Id(UUID claimId);
}
