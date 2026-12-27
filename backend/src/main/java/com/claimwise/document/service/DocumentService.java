package com.claimwise.document.service;

import com.claimwise.claim.domain.Claim;
import com.claimwise.claim.domain.ClaimStatus;
import com.claimwise.claim.service.ClaimService;
import com.claimwise.document.config.DocumentProperties;
import com.claimwise.document.domain.ClaimDocument;
import com.claimwise.document.domain.DocumentType;
import com.claimwise.document.repository.ClaimDocumentRepository;
import com.claimwise.document.web.ClaimDocumentResponse;
import com.claimwise.document.web.ClaimDocumentSummaryResponse;
import com.claimwise.identity.domain.User;
import com.claimwise.identity.repository.UserRepository;
import com.claimwise.security.UserPrincipal;
import com.claimwise.shared.exception.ApiException;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.tika.Tika;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DocumentService {

    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "application/pdf", ".pdf",
            "image/jpeg", ".jpg",
            "image/png", ".png"
    );

    private final Tika tika = new Tika();
    private final ClaimDocumentRepository documentRepository;
    private final ClaimService claimService;
    private final UserRepository userRepository;
    private final DocumentStorageService storageService;
    private final DocumentTextExtractionService extractionService;
    private final DocumentProperties properties;

    public DocumentService(
            ClaimDocumentRepository documentRepository,
            ClaimService claimService,
            UserRepository userRepository,
            DocumentStorageService storageService,
            DocumentTextExtractionService extractionService,
            DocumentProperties properties
    ) {
        this.documentRepository = documentRepository;
        this.claimService = claimService;
        this.userRepository = userRepository;
        this.storageService = storageService;
        this.extractionService = extractionService;
        this.properties = properties;
    }

    @Transactional
    public ClaimDocumentResponse upload(
            UUID claimId,
            MultipartFile file,
            DocumentType documentType,
            UserPrincipal principal
    ) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Select a non-empty file to upload.");
        }
        if (file.getSize() > properties.maxFileSizeBytes()) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "File exceeds the maximum allowed size of 10 MB.");
        }
        Claim claim = claimService.requireUploadableClaim(claimId, principal);
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Could not read the uploaded file.");
        }

        String sanitizedName = sanitizeFilename(file.getOriginalFilename());
        String detectedMime = tika.detect(bytes, sanitizedName);
        String extension = ALLOWED_TYPES.get(detectedMime);
        if (extension == null) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported file type (" + detectedMime + "). Only PDF, JPEG, and PNG files are accepted."
            );
        }

        String sha256 = sha256Hex(bytes);
        String storageKey = storageService.store(claimId, extension, bytes);
        User uploader = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Authentication is required."));

        ClaimDocument document;
        try {
            document = new ClaimDocument(
                    claim,
                    uploader,
                    documentType == null ? DocumentType.OTHER : documentType,
                    sanitizedName,
                    storageKey,
                    detectedMime,
                    bytes.length,
                    sha256
            );
            document.markProcessing();
            applyExtraction(document, extractionService.extract(bytes, detectedMime));
            document = documentRepository.save(document);
        } catch (RuntimeException ex) {
            storageService.deleteQuietly(storageKey);
            throw ex;
        }
        return ClaimDocumentResponse.from(document);
    }

    @Transactional(readOnly = true)
    public List<ClaimDocumentSummaryResponse> list(UUID claimId, UserPrincipal principal) {
        claimService.requireReadableClaim(claimId, principal);
        return documentRepository.findByClaim_IdOrderByCreatedAtDesc(claimId)
                .stream()
                .map(ClaimDocumentSummaryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ClaimDocumentResponse get(UUID claimId, UUID documentId, UserPrincipal principal) {
        claimService.requireReadableClaim(claimId, principal);
        return ClaimDocumentResponse.from(findOrThrow(claimId, documentId));
    }

    @Transactional(readOnly = true)
    public DocumentContent loadContent(UUID claimId, UUID documentId, UserPrincipal principal) {
        claimService.requireReadableClaim(claimId, principal);
        ClaimDocument doc = findOrThrow(claimId, documentId);
        return new DocumentContent(
                storageService.loadAsResource(doc.getStorageKey()),
                doc.getContentType(),
                doc.getOriginalFilename(),
                doc.getSizeBytes()
        );
    }

    @Transactional
    public ClaimDocumentResponse reprocess(UUID claimId, UUID documentId, UserPrincipal principal) {
        claimService.requireUploadableClaim(claimId, principal);
        ClaimDocument doc = findOrThrow(claimId, documentId);
        byte[] bytes = storageService.readBytes(doc.getStorageKey());
        doc.markProcessing();
        applyExtraction(doc, extractionService.extract(bytes, doc.getContentType()));
        return ClaimDocumentResponse.from(documentRepository.save(doc));
    }

    @Transactional
    public void delete(UUID claimId, UUID documentId, UserPrincipal principal) {
        Claim claim = claimService.requireReadableClaim(claimId, principal);
        String role = principal.getRole();
        boolean allowed = "ADMIN".equals(role)
                || ("CUSTOMER".equals(role)
                && claim.getCustomer().getId().equals(principal.getId())
                && (claim.getStatus() == ClaimStatus.DRAFT
                || claim.getStatus() == ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED));
        if (!allowed) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot delete documents from this claim.");
        }
        ClaimDocument doc = findOrThrow(claimId, documentId);
        String key = doc.getStorageKey();
        documentRepository.delete(doc);
        storageService.deleteQuietly(key);
    }

    private ClaimDocument findOrThrow(UUID claimId, UUID documentId) {
        return documentRepository.findByIdAndClaim_Id(documentId, claimId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document not found."));
    }

    private void applyExtraction(ClaimDocument doc, ExtractionResult result) {
        if (result.success()) {
            doc.markCompleted(result.method(), result.text(), result.pageCount());
        } else {
            doc.markFailed(result.method(), result.errorMessage(), result.pageCount());
        }
    }

    private String sanitizeFilename(String raw) {
        if (!StringUtils.hasText(raw)) {
            return "document";
        }
        String base = raw.replace('\\', '/');
        int slash = base.lastIndexOf('/');
        if (slash >= 0) {
            base = base.substring(slash + 1);
        }
        base = base.replaceAll("[^a-zA-Z0-9._\\- ]", "_").trim();
        if (!StringUtils.hasText(base)) {
            return "document";
        }
        return base.length() > 255 ? base.substring(0, 255) : base;
    }

    private String sha256Hex(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm is unavailable", ex);
        }
    }

    public record DocumentContent(Resource resource, String contentType, String filename, long sizeBytes) {
    }
}
