package com.insuretech.workbench.controller;

import com.insuretech.workbench.enums.ClaimStatus;
import com.insuretech.workbench.experience.*;
import com.insuretech.workbench.services.ClaimQueryService;
import com.insuretech.workbench.services.ClaimService;
import com.insuretech.workbench.services.DocumentService;
import jakarta.validation.Valid;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
class ClaimController {
    private static final String ADJUSTER = "X-Adjuster-Id";

    private final ClaimService service;
    private final ClaimQueryService queries;
    private final DocumentService documents;

    ClaimController(ClaimService service, ClaimQueryService queries, DocumentService documents) {
        this.service = service;
        this.queries = queries;
        this.documents = documents;
    }

    @GetMapping("/adjusters")
    List<AdjusterResponse> adjusters() {
        return queries.adjusters();
    }

    @GetMapping("/claims")
    List<ClaimSummaryResponse> caseload(@RequestParam(required = false) String assignee,
                                        @RequestParam(required = false) ClaimStatus status,
                                        @RequestParam(required = false) String market,
                                        @RequestParam(required = false) String q) {
        return queries.caseload(assignee, status, market, q);
    }

    @GetMapping("/exposure")
    List<ExposureResponse> exposure(@RequestParam(required = false) String assignee) {
        return queries.exposure(assignee);
    }

    @GetMapping("/claims/{claimId}")
    ClaimDetailResponse detail(@PathVariable String claimId) {
        return queries.detail(claimId);
    }

    @PostMapping("/claims/{claimId}/status")
    ClaimDetailResponse status(@PathVariable String claimId, @RequestHeader(ADJUSTER) String actor,
                               @Valid @RequestBody StatusChangeRequest r) {
        service.changeStatus(claimId, r.toStatus(), r.expectedVersion(), r.note(), actor);
        return queries.detail(claimId);
    }

    @PutMapping("/claims/{claimId}/reserve")
    ClaimDetailResponse reserve(@PathVariable String claimId, @RequestHeader(ADJUSTER) String actor,
                                @Valid @RequestBody ReserveChangeRequest r) {
        service.changeReserve(claimId, r.amount(), r.expectedVersion(), r.reason(), actor);
        return queries.detail(claimId);
    }

    @PostMapping("/claims/{claimId}/documents")
    ClaimDetailResponse upload(@PathVariable String claimId, @RequestHeader(ADJUSTER) String actor,
                               @RequestParam MultipartFile file) throws IOException {
        documents.store(claimId, file.getOriginalFilename(), file.getBytes(), actor);
        return queries.detail(claimId);
    }

    @GetMapping("/claims/{claimId}/documents/{documentId}")
    ResponseEntity<Resource> download(@PathVariable String claimId, @PathVariable UUID documentId) {
        var found = documents.find(claimId, documentId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(found.document().getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(found.document().getFileName(), StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(new FileSystemResource(found.path()));
    }

    @PostMapping("/claims/{claimId}/messages")
    ClaimDetailResponse message(@PathVariable String claimId, @RequestHeader(ADJUSTER) String actor,
                                @Valid @RequestBody MessageRequest r) {
        service.sendMessage(claimId, r.id(), r.body(), actor);
        return queries.detail(claimId);
    }

    @PostMapping("/claims/{claimId}/messages/{messageId}/retry")
    ClaimDetailResponse retry(@PathVariable String claimId, @PathVariable UUID messageId,
                              @RequestHeader(ADJUSTER) String actor) {
        service.retryMessage(claimId, messageId, actor);
        return queries.detail(claimId);
    }
}
