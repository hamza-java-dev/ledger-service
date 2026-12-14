package io.github.hamzajavadev.ledger.hold;

import io.github.hamzajavadev.ledger.account.Account;
import io.github.hamzajavadev.ledger.account.AccountLocks;
import io.github.hamzajavadev.ledger.error.LedgerException;
import io.github.hamzajavadev.ledger.money.Amounts;
import io.github.hamzajavadev.ledger.transfer.Journal;
import io.github.hamzajavadev.ledger.transfer.Transfer;
import io.github.hamzajavadev.ledger.transfer.TransferCommand;
import io.github.hamzajavadev.ledger.transfer.TransferResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Map;
import java.util.UUID;

@Service
public class HoldService {

    private final HoldRepository holds;
    private final AccountLocks accountLocks;
    private final Journal journal;
    private final Clock clock;

    public HoldService(HoldRepository holds, AccountLocks accountLocks, Journal journal, Clock clock) {
        this.holds = holds;
        this.accountLocks = accountLocks;
        this.journal = journal;
        this.clock = clock;
    }

    @Transactional
    public HoldView place(PlaceHoldRequest request) {
        String currency = Amounts.currency(request.currency());
        BigDecimal amount = Amounts.amount(request.amount(), currency);
        Account account = accountLocks.lock(request.accountId()).get(request.accountId());
        account.requireCurrency(currency);
        account.reserve(amount);
        return HoldView.from(holds.save(Hold.place(account.getId(), amount, currency, clock.instant())));
    }

    @Transactional(readOnly = true)
    public HoldView get(UUID holdId) {
        return holds.findById(holdId)
                .map(HoldView::from)
                .orElseThrow(() -> LedgerException.notFound("Hold", holdId));
    }

    @Transactional
    public TransferResult capture(UUID holdId, CaptureHoldRequest request) {
        Hold hold = lockHold(holdId);
        TransferCommand command = TransferCommand.of(hold.getAccountId(), request.creditAccountId(),
                hold.getAmount(), hold.getCurrency(), request.reference());
        String key = "hold:" + holdId + ":capture";
        return journal.replay(key, command)
                .map(TransferResult::replayed)
                .orElseGet(() -> book(hold, key, command));
    }

    @Transactional
    public HoldView release(UUID holdId) {
        Hold hold = lockHold(holdId);
        return hold.getStatus() == HoldStatus.RELEASED ? HoldView.from(hold) : releaseActive(hold);
    }

    private TransferResult book(Hold hold, String key, TransferCommand command) {
        hold.requireActive();
        Map<UUID, Account> locked = accountLocks.lock(command.debitAccountId(), command.creditAccountId());
        Account credit = locked.get(command.creditAccountId());
        credit.requireCurrency(command.currency());
        locked.get(command.debitAccountId()).debitReserved(command.amount());
        credit.credit(command.amount());
        Transfer transfer = journal.record(key, command, hold.getId());
        hold.capture(transfer.getId(), clock.instant());
        return TransferResult.created(transfer);
    }

    private HoldView releaseActive(Hold hold) {
        hold.requireActive();
        accountLocks.lock(hold.getAccountId()).get(hold.getAccountId()).releaseReserved(hold.getAmount());
        hold.release(clock.instant());
        return HoldView.from(hold);
    }

    private Hold lockHold(UUID holdId) {
        return holds.findByIdForUpdate(holdId).orElseThrow(() -> LedgerException.notFound("Hold", holdId));
    }
}
