package com.claimwise.document.web;

import com.claimwise.document.domain.DocumentType;
import com.claimwise.document.service.DocumentService;
import com.claimwise.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/claims/{claimId}/documents")
@Tag(name = "Claim documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CLAIM_OFFICER', 'INVESTIGATOR', 'ADMIN')")
    @Operation(summary = "List documents attached to a claim")
    public List<ClaimDocumentSummaryResponse> list(
            @PathVariable UUID claimId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return documentService.list(claimId, principal);
    }

    @GetMapping("/{documentId}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CLAIM_OFFICER', 'INVESTIGATOR', 'ADMIN')")
    @Operation(summary = "Get document metadata and extracted text")
    public ClaimDocumentResponse get(
            @PathVariable UUID claimId,
            @PathVariable UUID documentId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return documentService.get(claimId, documentId, principal);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CLAIM_OFFICER', 'ADMIN')")
    @Operation(summary = "Upload a supporting PDF, JPEG, or PNG document to a claim")
    public ResponseEntity<ClaimDocumentResponse> upload(
            @PathVariable UUID claimId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "documentType", defaultValue = "OTHER") DocumentType documentType,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(documentService.upload(claimId, file, documentType, principal));
    }

    @GetMapping("/{documentId}/content")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CLAIM_OFFICER', 'INVESTIGATOR', 'ADMIN')")
    @Operation(summary = "Stream or download a claim document")
    public ResponseEntity<Resource> content(
            @PathVariable UUID claimId,
            @PathVariable UUID documentId,
            @RequestParam(defaultValue = "false") boolean download,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        DocumentService.DocumentContent doc = documentService.loadContent(claimId, documentId, principal);
        ContentDisposition disposition = (download ? ContentDisposition.attachment() : ContentDisposition.inline())
                .filename(doc.filename(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(doc.contentType()))
                .contentLength(doc.sizeBytes())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(doc.resource());
    }

    @PostMapping("/{documentId}/reprocess")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CLAIM_OFFICER', 'ADMIN')")
    @Operation(summary = "Retry text extraction / OCR on an uploaded document")
    public ClaimDocumentResponse reprocess(
            @PathVariable UUID claimId,
            @PathVariable UUID documentId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return documentService.reprocess(claimId, documentId, principal);
    }

    @DeleteMapping("/{documentId}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    @Operation(summary = "Delete an uploaded document")
    public ResponseEntity<Void> delete(
            @PathVariable UUID claimId,
            @PathVariable UUID documentId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        documentService.delete(claimId, documentId, principal);
        return ResponseEntity.noContent().build();
    }
}
