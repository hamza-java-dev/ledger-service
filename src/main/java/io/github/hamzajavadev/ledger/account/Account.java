package io.github.hamzajavadev.ledger.account;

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
@Table(name = "account")
public class Account {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private AccountType type;

    @Column(name = "balance", nullable = false, precision = 19, scale = 4)
    private BigDecimal balance;

    @Column(name = "held", nullable = false, precision = 19, scale = 4)
    private BigDecimal held;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    protected Account() {
    }

    private Account(String name, String currency, AccountType type, Instant createdAt) {
        this.id = UUID.randomUUID();
        this.name = name;
        this.currency = currency;
        this.type = type;
        this.balance = BigDecimal.ZERO;
        this.held = BigDecimal.ZERO;
        this.createdAt = createdAt;
    }

    public static Account open(String name, String currency, AccountType type, Instant now) {
        return new Account(name, currency, type, now);
    }

    public BigDecimal available() {
        return balance.subtract(held);
    }

    public void requireCurrency(String expected) {
        if (!currency.equals(expected)) {
            throw LedgerException.currencyMismatch(id, currency, expected);
        }
    }

    public void debit(BigDecimal amount) {
        requireAvailable(amount);
        balance = balance.subtract(amount);
    }

    public void credit(BigDecimal amount) {
        balance = balance.add(amount);
    }

    public void reserve(BigDecimal amount) {
        requireAvailable(amount);
        held = held.add(amount);
    }

    public void releaseReserved(BigDecimal amount) {
        held = held.subtract(amount);
    }

    public void debitReserved(BigDecimal amount) {
        held = held.subtract(amount);
        balance = balance.subtract(amount);
    }

    private void requireAvailable(BigDecimal amount) {
        if (type.mustStayFunded() && available().compareTo(amount) < 0) {
            throw LedgerException.insufficientFunds(id, available(), amount);
        }
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCurrency() {
        return currency;
    }

    public AccountType getType() {
        return type;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public BigDecimal getHeld() {
        return held;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
