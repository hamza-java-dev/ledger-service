package io.github.hamzajavadev.ledger.transfer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static io.github.hamzajavadev.ledger.money.Amounts.atCurrencyScale;

public record TransferView(
        UUID id,
        UUID debitAccountId,
        UUID creditAccountId,
        BigDecimal amount,
        String currency,
        String reference,
        UUID holdId,
        Instant createdAt) {

    public static TransferView from(Transfer transfer) {
        return new TransferView(
                transfer.getId(),
                transfer.getDebitAccountId(),
                transfer.getCreditAccountId(),
                atCurrencyScale(transfer.getAmount(), transfer.getCurrency()),
                transfer.getCurrency(),
                transfer.getReference(),
                transfer.getHoldId(),
                transfer.getCreatedAt());
    }
}
