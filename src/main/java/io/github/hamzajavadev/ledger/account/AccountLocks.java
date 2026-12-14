package io.github.hamzajavadev.ledger.account;

import io.github.hamzajavadev.ledger.error.LedgerException;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
public class AccountLocks {

    private final AccountRepository accounts;

    public AccountLocks(AccountRepository accounts) {
        this.accounts = accounts;
    }

    public Map<UUID, Account> lock(UUID... accountIds) {
        return Stream.of(accountIds)
                .distinct()
                .sorted()
                .map(id -> accounts.findByIdForUpdate(id).orElseThrow(() -> LedgerException.notFound("Account", id)))
                .collect(Collectors.toMap(Account::getId, Function.identity()));
    }
}
