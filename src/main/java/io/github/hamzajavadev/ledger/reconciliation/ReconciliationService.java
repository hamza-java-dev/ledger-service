package io.github.hamzajavadev.ledger.reconciliation;

import io.github.hamzajavadev.ledger.reconciliation.ReconciliationReport.AccountMismatch;
import io.github.hamzajavadev.ledger.reconciliation.ReconciliationReport.CurrencyTotal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static io.github.hamzajavadev.ledger.money.Amounts.atCurrencyScale;

@Service
public class ReconciliationService {

    private final ReconciliationRepository queries;

    ReconciliationService(ReconciliationRepository queries) {
        this.queries = queries;
    }

    @Transactional(readOnly = true)
    public ReconciliationReport report() {
        List<CurrencyTotal> currencies = queries.currencyTotals().stream()
                .map(row -> new CurrencyTotal(row.getCurrency(),
                        atCurrencyScale(row.getTotal(), row.getCurrency()),
                        row.getTotal().signum() == 0))
                .toList();
        List<AccountMismatch> mismatches = queries.accountMismatches().stream()
                .map(row -> new AccountMismatch(row.getAccountId(), row.getBalance(), row.getPostedTotal(),
                        row.getHeld(), row.getActiveHolds()))
                .toList();
        boolean balanced = mismatches.isEmpty() && currencies.stream().allMatch(CurrencyTotal::balanced);
        return new ReconciliationReport(balanced, currencies, mismatches);
    }
}
