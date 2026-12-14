package io.github.hamzajavadev.ledger.hold;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CaptureHoldRequest(
        @NotNull UUID creditAccountId,
        @Size(max = 140) String reference) {
}
