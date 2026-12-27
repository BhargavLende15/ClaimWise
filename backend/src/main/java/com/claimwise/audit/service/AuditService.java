package com.claimwise.audit.service;

import com.claimwise.audit.domain.AuditEvent;
import com.claimwise.audit.repository.AuditEventRepository;
import com.claimwise.audit.web.AuditEventResponse;
import com.claimwise.identity.domain.User;
import com.claimwise.shared.web.PageResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class AuditService {

    private final AuditEventRepository auditEventRepository;
    private final ObjectMapper objectMapper;

    public AuditService(AuditEventRepository auditEventRepository, ObjectMapper objectMapper) {
        this.auditEventRepository = auditEventRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void record(
            String entityType,
            UUID entityId,
            UUID claimId,
            String action,
            User actor,
            String reason,
            Map<String, ?> metadata
    ) {
        String metadataJson = null;
        if (metadata != null && !metadata.isEmpty()) {
            try {
                metadataJson = objectMapper.writeValueAsString(metadata);
            } catch (Exception ignored) {
                metadataJson = null;
            }
        }
        AuditEvent event = new AuditEvent(
                entityType,
                entityId,
                claimId,
                action,
                actor,
                actor.getRole().getName().name(),
                StringUtils.hasText(reason) ? reason.trim() : null,
                metadataJson
        );
        auditEventRepository.save(event);
    }

    @Transactional(readOnly = true)
    public List<AuditEventResponse> listForClaim(UUID claimId) {
        return auditEventRepository.findByClaimIdOrderByOccurredAtDesc(claimId)
                .stream()
                .map(AuditEventResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditEventResponse> search(
            UUID claimId,
            String entityType,
            String action,
            Pageable pageable
    ) {
        Specification<AuditEvent> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (claimId != null) {
                predicates.add(cb.equal(root.get("claimId"), claimId));
            }
            if (StringUtils.hasText(entityType)) {
                predicates.add(cb.equal(root.get("entityType"), entityType.trim().toUpperCase()));
            }
            if (StringUtils.hasText(action)) {
                predicates.add(cb.equal(root.get("action"), action.trim().toUpperCase()));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        Page<AuditEventResponse> page = auditEventRepository.findAll(spec, pageable).map(AuditEventResponse::from);
        return PageResponse.from(page);
    }
}
