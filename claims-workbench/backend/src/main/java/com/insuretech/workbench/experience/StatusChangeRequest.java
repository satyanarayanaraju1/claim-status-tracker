package com.insuretech.workbench.experience;

import com.insuretech.workbench.enums.ClaimStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StatusChangeRequest(@NotNull ClaimStatus toStatus, @NotNull Long expectedVersion,
                                  @Size(max = 500) String note) {
}
