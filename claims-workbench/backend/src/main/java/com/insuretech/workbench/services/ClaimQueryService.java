package com.insuretech.workbench.services;

import com.insuretech.workbench.data.Claim;
import com.insuretech.workbench.data.Repairer;
import com.insuretech.workbench.enums.ClaimStatus;
import com.insuretech.workbench.exceptions.NotFoundException;
import com.insuretech.workbench.experience.*;
import com.insuretech.workbench.experience.ClaimDetailResponse.*;
import com.insuretech.workbench.repository.*;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class ClaimQueryService {
    private final ClaimRepository claims;
    private final ClaimEventRepository events;
    private final DocumentRepository documents;
    private final RepairerMessageRepository messages;
    private final RepairerRepository repairers;
    private final AdjusterRepository adjusters;

    ClaimQueryService(ClaimRepository claims, ClaimEventRepository events, DocumentRepository documents,
                      RepairerMessageRepository messages, RepairerRepository repairers,
                      AdjusterRepository adjusters) {
        this.claims = claims;
        this.events = events;
        this.documents = documents;
        this.messages = messages;
        this.repairers = repairers;
        this.adjusters = adjusters;
    }

    public List<AdjusterResponse> adjusters() {
        return adjusters.findAll().stream().map(a -> new AdjusterResponse(a.getId(), a.getName())).toList();
    }

    public List<ClaimSummaryResponse> caseload(String assignee, ClaimStatus status, String market, String q) {
        String like = blankToNull(q) == null ? null : "%" + q.strip().toLowerCase(Locale.ROOT) + "%";
        return claims.caseload(blankToNull(assignee), status, blankToNull(market), like).stream()
                .map(ClaimSummaryResponse::of).toList();
    }

    public List<ExposureResponse> exposure(String assignee) {
        Map<String, List<Claim>> byMarket = claims.caseload(blankToNull(assignee), null, null, null).stream()
                .filter(c -> !c.getStatus().closed())
                .collect(Collectors.groupingBy(c -> c.getMarket() + " " + c.getPolicy().getCurrency(),
                        TreeMap::new, Collectors.toList()));
        return byMarket.values().stream().map(open -> new ExposureResponse(
                open.getFirst().getMarket(), open.getFirst().getPolicy().getCurrency(), open.size(),
                sum(open.stream().map(Claim::getReserve).toList()),
                sum(open.stream().map(Claim::getPaid).toList()),
                sum(open.stream().map(Claim::outstanding).toList()))).toList();
    }

    public ClaimDetailResponse detail(String claimId) {
        Claim c = claims.findById(claimId).orElseThrow(() -> new NotFoundException("Claim"));
        var p = c.getPolicy();
        String repairer = c.getRepairerId() == null ? null
                : repairers.findById(c.getRepairerId()).map(Repairer::getName).orElse(null);
        return new ClaimDetailResponse(ClaimSummaryResponse.of(c), c.getVersion(), c.getDescription(),
                c.getIncidentDate(), c.getClaimantEmail(), c.getClaimantPhone(),
                new PolicyView(p.getNumber(), p.getProduct(), p.getSumInsured(), p.getValidFrom(), p.getValidTo()),
                c.getReserve(), c.getPaid(), repairer,
                c.getStatus().allowedNext().stream().map(s -> new Transition(s, s.requiresNote())).toList(),
                events.findByClaimIdOrderByIdDesc(claimId).stream()
                        .map(e -> new EventView(e.getType(), e.getDetail(), e.getActor(), e.getAt())).toList(),
                documents.findByClaimIdOrderByUploadedAtDesc(claimId).stream()
                        .map(d -> new DocumentView(d.getId(), d.getFileName(), d.getSizeBytes(), d.getUploadedBy(),
                                d.getUploadedAt())).toList(),
                messages.findByClaimIdOrderByCreatedAt(claimId).stream()
                        .map(m -> new MessageView(m.getId(), m.getBody(), m.getSentBy(), m.getState(),
                                m.getAttempts(), m.getLastError(), m.getCreatedAt())).toList());
    }

    private static BigDecimal sum(List<BigDecimal> values) {
        return values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
