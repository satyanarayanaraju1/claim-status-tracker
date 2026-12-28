package com.insuretech.claims.controller;

import com.insuretech.claims.enums.ClaimStatus;
import com.insuretech.claims.experience.AdjusterResponse;
import com.insuretech.claims.experience.ClaimDetailResponse;
import com.insuretech.claims.experience.ClaimSummaryResponse;
import com.insuretech.claims.experience.StatusChangeRequest;
import com.insuretech.claims.experience.TrackingResponse;
import com.insuretech.claims.services.ClaimQueryService;
import com.insuretech.claims.services.ClaimService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class ClaimController {
    private final ClaimService service;
    private final ClaimQueryService queries;

    ClaimController(ClaimService service, ClaimQueryService queries) {
        this.service = service;
        this.queries = queries;
    }

    @GetMapping("/adjusters")
    List<AdjusterResponse> adjusters() {
        return queries.adjusters();
    }

    @GetMapping("/claims")
    List<ClaimSummaryResponse> search(@RequestParam(required = false) String q,
                               @RequestParam(required = false) ClaimStatus status) {
        return queries.search(q, status);
    }

    @GetMapping("/claims/{claimId}")
    ClaimDetailResponse detail(@PathVariable String claimId) {
        return queries.detail(claimId);
    }

    @PostMapping("/claims/{claimId}/status")
    ClaimDetailResponse changeStatus(@PathVariable String claimId, @RequestHeader("X-Adjuster-Id") String adjusterId,
                              @Valid @RequestBody StatusChangeRequest change) {
        service.changeStatus(claimId, change.toStatus(), change.expectedVersion(), change.note(), adjusterId);
        return queries.detail(claimId);
    }

    @GetMapping("/track/{token}")
    TrackingResponse track(@PathVariable UUID token) {
        return queries.tracking(token);
    }
}
