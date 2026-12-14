package io.github.hamzajavadev.ledger.transfer;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transfer")
public class Transfer {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "idempotency_key", nullable = false, length = 120)
    private String idempotencyKey;

    @Column(name = "request_hash", nullable = false, length = 64)
    private String requestHash;

    @Column(name = "debit_account_id", nullable = false)
    private UUID debitAccountId;

    @Column(name = "credit_account_id", nullable = false)
    private UUID creditAccountId;

    @Column(name = "amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "reference", length = 140)
    private String reference;

    @Column(name = "hold_id")
    private UUID holdId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Transfer() {
    }

    private Transfer(String idempotencyKey, TransferCommand command, UUID holdId, Instant createdAt) {
        this.id = UUID.randomUUID();
        this.idempotencyKey = idempotencyKey;
        this.requestHash = command.fingerprint();
        this.debitAccountId = command.debitAccountId();
        this.creditAccountId = command.creditAccountId();
        this.amount = command.amount();
        this.currency = command.currency();
        this.reference = command.reference();
        this.holdId = holdId;
        this.createdAt = createdAt;
    }

    static Transfer of(String idempotencyKey, TransferCommand command, UUID holdId, Instant now) {
        return new Transfer(idempotencyKey, command, holdId, now);
    }

    public UUID getId() {
        return id;
    }

    public String getRequestHash() {
        return requestHash;
    }

    public UUID getDebitAccountId() {
        return debitAccountId;
    }

    public UUID getCreditAccountId() {
        return creditAccountId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public String getReference() {
        return reference;
    }

    public UUID getHoldId() {
        return holdId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
