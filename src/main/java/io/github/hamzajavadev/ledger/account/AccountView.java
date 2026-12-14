package io.github.hamzajavadev.ledger.account;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static io.github.hamzajavadev.ledger.money.Amounts.atCurrencyScale;

public record AccountView(
        UUID id,
        String name,
        String currency,
        AccountType type,
        BigDecimal balance,
        BigDecimal held,
        BigDecimal available,
        Instant createdAt) {

    public static AccountView from(Account account) {
        String currency = account.getCurrency();
        return new AccountView(
                account.getId(),
                account.getName(),
                currency,
                account.getType(),
                atCurrencyScale(account.getBalance(), currency),
                atCurrencyScale(account.getHeld(), currency),
                atCurrencyScale(account.available(), currency),
                account.getCreatedAt());
    }
}
