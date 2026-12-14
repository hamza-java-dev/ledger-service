package io.github.hamzajavadev.ledger.transfer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static io.github.hamzajavadev.ledger.money.Amounts.atCurrencyScale;

public record PostingView(UUID id, UUID transferId, BigDecimal amount, String currency, Instant createdAt) {

    static PostingView from(Posting posting) {
        return new PostingView(
                posting.getId(),
                posting.getTransferId(),
                atCurrencyScale(posting.getAmount(), posting.getCurrency()),
                posting.getCurrency(),
                posting.getCreatedAt());
    }
}
