package io.github.hamzajavadev.ledger.transfer;

import io.github.hamzajavadev.ledger.error.LedgerException;
import io.github.hamzajavadev.ledger.money.Amounts;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record TransferCommand(
        UUID debitAccountId,
        UUID creditAccountId,
        BigDecimal amount,
        String currency,
        String reference) {

    public static TransferCommand from(TransferRequest request) {
        String currency = Amounts.currency(request.currency());
        return of(request.debitAccountId(), request.creditAccountId(),
                Amounts.amount(request.amount(), currency), currency, request.reference());
    }

    public static TransferCommand of(UUID debitAccountId, UUID creditAccountId, BigDecimal amount,
                                     String currency, String reference) {
        return Optional.of(new TransferCommand(debitAccountId, creditAccountId, amount, currency, reference))
                .filter(command -> !command.debitAccountId().equals(command.creditAccountId()))
                .orElseThrow(LedgerException::sameAccount);
    }

    public String fingerprint() {
        String canonical = String.join("|",
                debitAccountId.toString(),
                creditAccountId.toString(),
                Amounts.atCurrencyScale(amount, currency).toPlainString(),
                currency,
                Objects.toString(reference, ""));
        return HexFormat.of().formatHex(sha256().digest(canonical.getBytes(StandardCharsets.UTF_8)));
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException missing) {
            throw new IllegalStateException("SHA-256 is required by every Java runtime", missing);
        }
    }
}
