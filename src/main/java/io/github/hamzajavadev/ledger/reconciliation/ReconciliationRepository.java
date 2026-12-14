package io.github.hamzajavadev.ledger.reconciliation;

import io.github.hamzajavadev.ledger.account.Account;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

interface ReconciliationRepository extends Repository<Account, UUID> {

    @Query(value = """
            select currency as currency, sum(amount) as total
            from posting
            group by currency
            order by currency
            """, nativeQuery = true)
    List<CurrencyTotalRow> currencyTotals();

    @Query(value = """
            select a.id as accountId,
                   a.balance as balance,
                   coalesce(p.total, 0) as postedTotal,
                   a.held as held,
                   coalesce(h.total, 0) as activeHolds
            from account a
            left join (select account_id, sum(amount) as total
                       from posting
                       group by account_id) p on p.account_id = a.id
            left join (select account_id, sum(amount) as total
                       from account_hold
                       where status = 'ACTIVE'
                       group by account_id) h on h.account_id = a.id
            where a.balance <> coalesce(p.total, 0)
               or a.held <> coalesce(h.total, 0)
            order by a.id
            """, nativeQuery = true)
    List<AccountMismatchRow> accountMismatches();

    interface CurrencyTotalRow {
        String getCurrency();

        BigDecimal getTotal();
    }

    interface AccountMismatchRow {
        UUID getAccountId();

        BigDecimal getBalance();

        BigDecimal getPostedTotal();

        BigDecimal getHeld();

        BigDecimal getActiveHolds();
    }
}
