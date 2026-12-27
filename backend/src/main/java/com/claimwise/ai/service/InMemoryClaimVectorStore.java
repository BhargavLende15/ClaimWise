package com.claimwise.ai.service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("test")
public class InMemoryClaimVectorStore implements ClaimVectorStore {

    private final Map<UUID, float[]> store = new ConcurrentHashMap<>();

    @Override
    public void upsert(UUID claimId, String modelName, String sourceText, float[] embedding) {
        store.put(claimId, embedding);
    }

    @Override
    public List<VectorMatch> findSimilar(UUID excludedClaimId, float[] queryEmbedding, int topK) {
        return store.entrySet().stream()
                .filter(entry -> !entry.getKey().equals(excludedClaimId))
                .map(entry -> new VectorMatch(entry.getKey(), cosineSimilarity(queryEmbedding, entry.getValue())))
                .sorted(Comparator.comparingDouble(VectorMatch::similarityScore).reversed())
                .limit(topK)
                .toList();
    }

    private static double cosineSimilarity(float[] a, float[] b) {
        int len = Math.min(a.length, b.length);
        double dot = 0.0;
        double normA = 0.0;
        double normB = 0.0;
        for (int i = 0; i < len; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        if (normA == 0.0 || normB == 0.0) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, dot / (Math.sqrt(normA) * Math.sqrt(normB))));
    }
}
