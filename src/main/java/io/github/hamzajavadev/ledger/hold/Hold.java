package io.github.hamzajavadev.ledger.hold;

import io.github.hamzajavadev.ledger.error.LedgerException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "account_hold")
public class Hold {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private HoldStatus status;

    @Column(name = "transfer_id")
    private UUID transferId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    protected Hold() {
    }

    private Hold(UUID accountId, BigDecimal amount, String currency, Instant createdAt) {
        this.id = UUID.randomUUID();
        this.accountId = accountId;
        this.amount = amount;
        this.currency = currency;
        this.status = HoldStatus.ACTIVE;
        this.createdAt = createdAt;
    }

    static Hold place(UUID accountId, BigDecimal amount, String currency, Instant now) {
        return new Hold(accountId, amount, currency, now);
    }

    void requireActive() {
        if (status != HoldStatus.ACTIVE) {
            throw LedgerException.holdNotActive(id, status.name());
        }
    }

    void capture(UUID transferId, Instant now) {
        requireActive();
        this.status = HoldStatus.CAPTURED;
        this.transferId = transferId;
        this.closedAt = now;
    }

    void release(Instant now) {
        requireActive();
        this.status = HoldStatus.RELEASED;
        this.closedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public UUID getAccountId() {
        return accountId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public HoldStatus getStatus() {
        return status;
    }

    public UUID getTransferId() {
        return transferId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getClosedAt() {
        return closedAt;
    }
}
