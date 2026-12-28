package com.insuretech.workbench.experience;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ReserveChangeRequest(@NotNull @DecimalMin("0") @Digits(integer = 14, fraction = 2) BigDecimal amount,
                                   @NotNull Long expectedVersion, @NotBlank @Size(max = 500) String reason) {
}
