package com.insuretech.claims.web;

import com.insuretech.claims.claim.ClaimService;
import com.insuretech.claims.claim.ClaimStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class ClaimController {
    record StatusChange(@NotNull ClaimStatus toStatus, @NotNull Long expectedVersion, @Size(max = 500) String note) {
    }

    private final ClaimService service;
    private final ClaimQueries queries;

    ClaimController(ClaimService service, ClaimQueries queries) {
        this.service = service;
        this.queries = queries;
    }

    @GetMapping("/adjusters")
    List<Views.AdjusterView> adjusters() {
        return queries.adjusters();
    }

    @GetMapping("/claims")
    List<Views.Summary> search(@RequestParam(required = false) String q,
                               @RequestParam(required = false) ClaimStatus status) {
        return queries.search(q, status);
    }

    @GetMapping("/claims/{claimId}")
    Views.Detail detail(@PathVariable String claimId) {
        return queries.detail(claimId);
    }

    @PostMapping("/claims/{claimId}/status")
    Views.Detail changeStatus(@PathVariable String claimId, @RequestHeader("X-Adjuster-Id") String adjusterId,
                              @Valid @RequestBody StatusChange change) {
        service.changeStatus(claimId, change.toStatus(), change.expectedVersion(), change.note(), adjusterId);
        return queries.detail(claimId);
    }

    @GetMapping("/track/{token}")
    Views.Tracking track(@PathVariable UUID token) {
        return queries.tracking(token);
    }
}
