package io.github.hamzajavadev.ledger.transfer;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "posting")
public class Posting {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "transfer_id", nullable = false)
    private UUID transferId;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Posting() {
    }

    private Posting(Transfer transfer, UUID accountId, BigDecimal amount) {
        this.id = UUID.randomUUID();
        this.transferId = transfer.getId();
        this.accountId = accountId;
        this.amount = amount;
        this.currency = transfer.getCurrency();
        this.createdAt = transfer.getCreatedAt();
    }

    static Posting debit(Transfer transfer) {
        return new Posting(transfer, transfer.getDebitAccountId(), transfer.getAmount().negate());
    }

    static Posting credit(Transfer transfer) {
        return new Posting(transfer, transfer.getCreditAccountId(), transfer.getAmount());
    }

    public UUID getId() {
        return id;
    }

    public UUID getTransferId() {
        return transferId;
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

    public Instant getCreatedAt() {
        return createdAt;
    }
}
