package com.insuretech.workbench.experience;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record MessageRequest(@NotNull UUID id, @NotBlank @Size(max = 1000) String body) {
}
