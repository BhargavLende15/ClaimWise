package com.claimwise.ai.service;

import java.util.List;
import java.util.UUID;

public interface ClaimVectorStore {

    void upsert(UUID claimId, String modelName, String sourceText, float[] embedding);

    List<VectorMatch> findSimilar(UUID excludedClaimId, float[] queryEmbedding, int topK);

    record VectorMatch(UUID claimId, double similarityScore) {
    }
}
