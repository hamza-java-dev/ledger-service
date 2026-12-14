package io.github.hamzajavadev.ledger.hold;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static io.github.hamzajavadev.ledger.money.Amounts.atCurrencyScale;

public record HoldView(
        UUID id,
        UUID accountId,
        BigDecimal amount,
        String currency,
        HoldStatus status,
        UUID transferId,
        Instant createdAt,
        Instant closedAt) {

    static HoldView from(Hold hold) {
        return new HoldView(
                hold.getId(),
                hold.getAccountId(),
                atCurrencyScale(hold.getAmount(), hold.getCurrency()),
                hold.getCurrency(),
                hold.getStatus(),
                hold.getTransferId(),
                hold.getCreatedAt(),
                hold.getClosedAt());
    }
}
