package io.github.hamzajavadev.ledger.hold;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record PlaceHoldRequest(
        @NotNull UUID accountId,
        @NotNull BigDecimal amount,
        @NotBlank String currency) {
}
