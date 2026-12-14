package io.github.hamzajavadev.ledger.transfer;

import io.github.hamzajavadev.ledger.account.Account;
import io.github.hamzajavadev.ledger.account.AccountLocks;
import io.github.hamzajavadev.ledger.account.AccountRepository;
import io.github.hamzajavadev.ledger.error.LedgerException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class TransferService {

    private static final Pattern CLIENT_KEY = Pattern.compile("[A-Za-z0-9_-]{1,100}");
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "createdAt", "id");

    private final TransactionTemplate transaction;
    private final AccountLocks accountLocks;
    private final Journal journal;
    private final TransferRepository transfers;
    private final PostingRepository postings;
    private final AccountRepository accounts;

    public TransferService(TransactionTemplate transaction, AccountLocks accountLocks, Journal journal,
                           TransferRepository transfers, PostingRepository postings, AccountRepository accounts) {
        this.transaction = transaction;
        this.accountLocks = accountLocks;
        this.journal = journal;
        this.transfers = transfers;
        this.postings = postings;
        this.accounts = accounts;
    }

    public TransferResult transfer(String idempotencyKey, TransferRequest request) {
        String key = clientKey(idempotencyKey);
        TransferCommand command = TransferCommand.from(request);
        try {
            return transaction.execute(status -> post(key, command));
        } catch (DataIntegrityViolationException concurrentInsert) {
            return transaction.execute(status -> journal.replay(key, command)
                    .map(TransferResult::replayed)
                    .orElseThrow(() -> concurrentInsert));
        }
    }

    @Transactional(readOnly = true)
    public TransferView get(UUID id) {
        return transfers.findById(id)
                .map(TransferView::from)
                .orElseThrow(() -> LedgerException.notFound("Transfer", id));
    }

    @Transactional(readOnly = true)
    public Page<PostingView> statement(UUID accountId, Pageable pageable) {
        return Optional.of(accountId)
                .filter(accounts::existsById)
                .map(id -> postings.findByAccountId(id,
                        PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), NEWEST_FIRST)))
                .map(page -> page.map(PostingView::from))
                .orElseThrow(() -> LedgerException.notFound("Account", accountId));
    }

    private TransferResult post(String key, TransferCommand command) {
        Map<UUID, Account> locked = accountLocks.lock(command.debitAccountId(), command.creditAccountId());
        return journal.replay(key, command)
                .map(TransferResult::replayed)
                .orElseGet(() -> book(key, command,
                        locked.get(command.debitAccountId()), locked.get(command.creditAccountId())));
    }

    private TransferResult book(String key, TransferCommand command, Account debit, Account credit) {
        debit.requireCurrency(command.currency());
        credit.requireCurrency(command.currency());
        debit.debit(command.amount());
        credit.credit(command.amount());
        return TransferResult.created(journal.record(key, command, null));
    }

    private static String clientKey(String idempotencyKey) {
        return Optional.ofNullable(idempotencyKey)
                .map(String::trim)
                .filter(key -> CLIENT_KEY.matcher(key).matches())
                .orElseThrow(LedgerException::invalidIdempotencyKey);
    }
}
