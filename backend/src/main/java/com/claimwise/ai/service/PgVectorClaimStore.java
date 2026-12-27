package com.claimwise.ai.service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Profile("!test")
public class PgVectorClaimStore implements ClaimVectorStore {

    private final JdbcTemplate jdbcTemplate;

    public PgVectorClaimStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void upsert(UUID claimId, String modelName, String sourceText, float[] embedding) {
        String literal = toVectorLiteral(embedding);
        jdbcTemplate.update("""
                INSERT INTO claim_embeddings (claim_id, model_name, source_text, embedding, updated_at)
                VALUES (?, ?, ?, ?::vector, ?)
                ON CONFLICT (claim_id) DO UPDATE
                SET model_name = EXCLUDED.model_name,
                    source_text = EXCLUDED.source_text,
                    embedding = EXCLUDED.embedding,
                    updated_at = EXCLUDED.updated_at
                """,
                claimId,
                modelName,
                sourceText,
                literal,
                Timestamp.from(Instant.now())
        );
    }

    @Override
    public List<VectorMatch> findSimilar(UUID excludedClaimId, float[] queryEmbedding, int topK) {
        String literal = toVectorLiteral(queryEmbedding);
        return jdbcTemplate.query("""
                SELECT claim_id, 1 - (embedding <=> ?::vector) AS similarity
                FROM claim_embeddings
                WHERE claim_id <> ?
                ORDER BY embedding <=> ?::vector ASC
                LIMIT ?
                """,
                (rs, rowNum) -> new VectorMatch(
                        rs.getObject("claim_id", UUID.class),
                        Math.max(0.0, Math.min(1.0, rs.getDouble("similarity")))
                ),
                literal,
                excludedClaimId,
                literal,
                topK
        );
    }

    private static String toVectorLiteral(float[] embedding) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < embedding.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(embedding[i]);
        }
        sb.append(']');
        return sb.toString();
    }
}
