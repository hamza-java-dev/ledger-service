package io.github.hamzajavadev.ledger.reconciliation;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ReconciliationReport(boolean balanced, List<CurrencyTotal> currencies, List<AccountMismatch> mismatches) {

    public record CurrencyTotal(String currency, BigDecimal total, boolean balanced) {
    }

    public record AccountMismatch(UUID accountId, BigDecimal balance, BigDecimal postedTotal,
                                  BigDecimal held, BigDecimal activeHolds) {
    }
}
