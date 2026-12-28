package com.insuretech.claims.experience;

import com.insuretech.claims.enums.ClaimStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StatusChangeRequest(@NotNull ClaimStatus toStatus, @NotNull Long expectedVersion,
                                  @Size(max = 500) String note) {
}
