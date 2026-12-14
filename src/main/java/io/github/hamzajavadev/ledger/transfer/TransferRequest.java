package io.github.hamzajavadev.ledger.transfer;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record TransferRequest(
        @NotNull UUID debitAccountId,
        @NotNull UUID creditAccountId,
        @NotNull BigDecimal amount,
        @NotBlank String currency,
        @Size(max = 140) String reference) {
}
