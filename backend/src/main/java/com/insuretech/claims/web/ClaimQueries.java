package com.insuretech.claims.web;

import com.insuretech.claims.claim.*;
import com.insuretech.claims.claim.ClaimExceptions.NotFound;
import com.insuretech.claims.notification.NotificationRepository;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** Read side. One snapshot per request, so version, history and notifications agree. */
@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
class ClaimQueries {
    private final ClaimRepository claims;
    private final StatusHistoryRepository history;
    private final AdjusterRepository adjusters;
    private final NotificationRepository notifications;

    ClaimQueries(ClaimRepository claims, StatusHistoryRepository history, AdjusterRepository adjusters,
                 NotificationRepository notifications) {
        this.claims = claims;
        this.history = history;
        this.adjusters = adjusters;
        this.notifications = notifications;
    }

    List<Views.AdjusterView> adjusters() {
        return adjusters.findAll().stream().map(a -> new Views.AdjusterView(a.getId(), a.getName())).toList();
    }

    List<Views.Summary> search(String q, ClaimStatus status) {
        String like = q == null || q.isBlank() ? null : "%" + q.strip().toLowerCase(Locale.ROOT) + "%";
        return claims.search(like, status).stream().map(Views.Summary::of).toList();
    }

    Views.Detail detail(String claimId) {
        Claim c = claims.findById(claimId).orElseThrow(NotFound::new);
        return new Views.Detail(c.getId(), c.getCustomerName(), c.getStatus(), c.getUpdatedAt(), c.getVersion(),
                c.getTrackingToken(),
                c.getStatus().allowedNext().stream()
                        .map(s -> new Views.Transition(s, s.requiresNote(), s.notifiesCustomer()))
                        .toList(),
                history.findByClaimIdOrderById(claimId).stream().map(Views.HistoryView::of).toList(),
                notifications.findByClaimIdOrderByHistoryIdAscChannelAsc(claimId).stream()
                        .map(Views.NotificationView::of).toList());
    }

    Views.Tracking tracking(UUID token) {
        Claim c = claims.findByTrackingToken(token).orElseThrow(NotFound::new);
        List<StatusHistory> entries = history.findByClaimIdOrderById(c.getId());
        String note = c.getStatus().requiresNote() && !entries.isEmpty() ? entries.getLast().getNote() : null;
        CustomerWording wording = CustomerWording.of(c.getStatus());
        return new Views.Tracking(c.getId(), c.getStatus(), wording.headline(), wording.nextStep(), note,
                c.getUpdatedAt(),
                entries.stream()
                        .map(h -> new Views.Step(h.getToStatus(), CustomerWording.of(h.getToStatus()).headline(),
                                h.getChangedAt()))
                        .toList());
    }
}
