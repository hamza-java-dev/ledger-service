package io.github.hamzajavadev.ledger.account;

import io.github.hamzajavadev.ledger.error.LedgerException;
import io.github.hamzajavadev.ledger.money.Amounts;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

@Service
public class AccountService {

    private final AccountRepository accounts;
    private final Clock clock;

    public AccountService(AccountRepository accounts, Clock clock) {
        this.accounts = accounts;
        this.clock = clock;
    }

    @Transactional
    public AccountView open(OpenAccountRequest request) {
        Account account = Account.open(request.name().trim(), Amounts.currency(request.currency()), request.type(), clock.instant());
        return AccountView.from(accounts.save(account));
    }

    @Transactional(readOnly = true)
    public AccountView get(UUID id) {
        return accounts.findById(id)
                .map(AccountView::from)
                .orElseThrow(() -> LedgerException.notFound("Account", id));
    }
}
