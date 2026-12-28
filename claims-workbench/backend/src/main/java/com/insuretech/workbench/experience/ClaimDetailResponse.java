package com.insuretech.workbench.experience;

import com.insuretech.workbench.enums.ClaimStatus;
import com.insuretech.workbench.enums.MessageState;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ClaimDetailResponse(ClaimSummaryResponse summary, long version, String description,
                                  LocalDate incidentDate, String claimantEmail, String claimantPhone,
                                  PolicyView policy, BigDecimal reserve, BigDecimal paid, String repairerName,
                                  List<Transition> allowedTransitions, List<EventView> events,
                                  List<DocumentView> documents, List<MessageView> messages) {
    public record PolicyView(String number, String product, BigDecimal sumInsured, LocalDate validFrom,
                             LocalDate validTo) {
    }

    public record Transition(ClaimStatus toStatus, boolean noteRequired) {
    }

    public record EventView(String type, String detail, String actor, Instant at) {
    }

    public record DocumentView(UUID id, String fileName, long sizeBytes, String uploadedBy, Instant uploadedAt) {
    }

    public record MessageView(UUID id, String body, String sentBy, MessageState state, int attempts,
                              String lastError, Instant createdAt) {
    }
}
