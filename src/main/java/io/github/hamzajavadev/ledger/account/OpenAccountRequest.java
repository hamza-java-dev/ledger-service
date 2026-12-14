package io.github.hamzajavadev.ledger.account;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record OpenAccountRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank String currency,
        @NotNull AccountType type) {
}
