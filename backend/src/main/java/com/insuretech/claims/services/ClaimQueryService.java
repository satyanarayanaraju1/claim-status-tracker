package com.insuretech.claims.services;

import com.insuretech.claims.data.Claim;
import com.insuretech.claims.data.StatusHistory;
import com.insuretech.claims.enums.ClaimStatus;
import com.insuretech.claims.exceptions.ClaimNotFoundException;
import com.insuretech.claims.experience.AdjusterResponse;
import com.insuretech.claims.experience.ClaimDetailResponse;
import com.insuretech.claims.experience.ClaimSummaryResponse;
import com.insuretech.claims.experience.HistoryResponse;
import com.insuretech.claims.experience.NotificationResponse;
import com.insuretech.claims.experience.TrackingResponse;
import com.insuretech.claims.experience.TrackingStepResponse;
import com.insuretech.claims.experience.TransitionResponse;
import com.insuretech.claims.repository.AdjusterRepository;
import com.insuretech.claims.repository.ClaimRepository;
import com.insuretech.claims.repository.NotificationRepository;
import com.insuretech.claims.repository.StatusHistoryRepository;
import com.insuretech.claims.utils.CustomerWording;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** Read side. One snapshot per request, so version, history and notifications agree. */
@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class ClaimQueryService {
    private final ClaimRepository claims;
    private final StatusHistoryRepository history;
    private final AdjusterRepository adjusters;
    private final NotificationRepository notifications;

    ClaimQueryService(ClaimRepository claims, StatusHistoryRepository history, AdjusterRepository adjusters,
                 NotificationRepository notifications) {
        this.claims = claims;
        this.history = history;
        this.adjusters = adjusters;
        this.notifications = notifications;
    }

    public List<AdjusterResponse> adjusters() {
        return adjusters.findAll().stream().map(a -> new AdjusterResponse(a.getId(), a.getName())).toList();
    }

    public List<ClaimSummaryResponse> search(String q, ClaimStatus status) {
        String like = q == null || q.isBlank() ? null : "%" + q.strip().toLowerCase(Locale.ROOT) + "%";
        return claims.search(like, status).stream().map(ClaimSummaryResponse::of).toList();
    }

    public ClaimDetailResponse detail(String claimId) {
        Claim c = claims.findById(claimId).orElseThrow(ClaimNotFoundException::new);
        return new ClaimDetailResponse(c.getId(), c.getCustomerName(), c.getStatus(), c.getUpdatedAt(), c.getVersion(),
                c.getTrackingToken(),
                c.getStatus().allowedNext().stream()
                        .map(s -> new TransitionResponse(s, s.requiresNote(), s.notifiesCustomer()))
                        .toList(),
                history.findByClaimIdOrderById(claimId).stream().map(HistoryResponse::of).toList(),
                notifications.findByClaimIdOrderByHistoryIdAscChannelAsc(claimId).stream()
                        .map(NotificationResponse::of).toList());
    }

    public TrackingResponse tracking(UUID token) {
        Claim c = claims.findByTrackingToken(token).orElseThrow(ClaimNotFoundException::new);
        List<StatusHistory> entries = history.findByClaimIdOrderById(c.getId());
        String note = c.getStatus().requiresNote() && !entries.isEmpty() ? entries.getLast().getNote() : null;
        CustomerWording wording = CustomerWording.of(c.getStatus());
        return new TrackingResponse(c.getId(), c.getStatus(), wording.headline(), wording.nextStep(), note,
                c.getUpdatedAt(),
                entries.stream()
                        .map(h -> new TrackingStepResponse(h.getToStatus(), CustomerWording.of(h.getToStatus()).headline(),
                                h.getChangedAt()))
                        .toList());
    }
}
