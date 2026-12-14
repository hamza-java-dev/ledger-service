package io.github.hamzajavadev.ledger.error;

import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.UUID;

public class LedgerException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    private LedgerException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus status() {
        return status;
    }

    public String code() {
        return code;
    }

    public static LedgerException notFound(String resource, UUID id) {
        return new LedgerException(HttpStatus.NOT_FOUND, "NOT_FOUND", "%s %s not found".formatted(resource, id));
    }

    public static LedgerException invalidCurrency(String currency) {
        return new LedgerException(HttpStatus.BAD_REQUEST, "INVALID_CURRENCY",
                "Unknown currency or one without minor units: %s".formatted(currency));
    }

    public static LedgerException invalidAmount(BigDecimal amount, String currency, int decimals) {
        return new LedgerException(HttpStatus.BAD_REQUEST, "INVALID_AMOUNT",
                "Amount must be above zero, at most 1000000000000 and use at most %d decimals for %s, got %s"
                        .formatted(decimals, currency, amount));
    }

    public static LedgerException invalidIdempotencyKey() {
        return new LedgerException(HttpStatus.BAD_REQUEST, "INVALID_IDEMPOTENCY_KEY",
                "Idempotency-Key must be 1 to 100 characters");
    }

    public static LedgerException sameAccount() {
        return new LedgerException(HttpStatus.BAD_REQUEST, "SAME_ACCOUNT",
                "Debit and credit account must be different");
    }

    public static LedgerException currencyMismatch(UUID accountId, String accountCurrency, String requested) {
        return new LedgerException(HttpStatus.UNPROCESSABLE_ENTITY, "CURRENCY_MISMATCH",
                "Account %s holds %s, not %s".formatted(accountId, accountCurrency, requested));
    }

    public static LedgerException insufficientFunds(UUID accountId, BigDecimal available, BigDecimal requested) {
        return new LedgerException(HttpStatus.UNPROCESSABLE_ENTITY, "INSUFFICIENT_FUNDS",
                "Account %s has %s available, %s requested".formatted(accountId, available, requested));
    }

    public static LedgerException idempotencyKeyReused(String key) {
        return new LedgerException(HttpStatus.CONFLICT, "IDEMPOTENCY_KEY_REUSED",
                "Key %s was already used for a different request".formatted(key));
    }

    public static LedgerException holdNotActive(UUID holdId, String status) {
        return new LedgerException(HttpStatus.CONFLICT, "HOLD_NOT_ACTIVE",
                "Hold %s is %s".formatted(holdId, status));
    }
}
