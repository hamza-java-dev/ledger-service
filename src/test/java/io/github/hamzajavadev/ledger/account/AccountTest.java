package io.github.hamzajavadev.ledger.account;

import io.github.hamzajavadev.ledger.error.LedgerException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccountTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void customerCannotSpendMoneyThatIsHeld() {
        Account account = customerWith("100.00");
        account.reserve(new BigDecimal("60.00"));

        assertThatThrownBy(() -> account.debit(new BigDecimal("40.01")))
                .isInstanceOfSatisfying(LedgerException.class, e -> assertThat(e.code()).isEqualTo("INSUFFICIENT_FUNDS"));
        assertThat(account.getBalance()).isEqualByComparingTo("100.00");
        assertThat(account.available()).isEqualByComparingTo("40.00");
    }

    @Test
    void customerCanSpendExactlyWhatIsAvailable() {
        Account account = customerWith("100.00");

        account.debit(new BigDecimal("100.00"));

        assertThat(account.getBalance()).isEqualByComparingTo("0");
    }

    @Test
    void internalAccountMayGoNegative() {
        Account funding = Account.open("funding", "USD", AccountType.INTERNAL, NOW);

        funding.debit(new BigDecimal("50.00"));

        assertThat(funding.getBalance()).isEqualByComparingTo("-50.00");
    }

    @Test
    void capturingReservedFundsLowersBalanceAndHeld() {
        Account account = customerWith("100.00");
        account.reserve(new BigDecimal("40.00"));

        account.debitReserved(new BigDecimal("40.00"));

        assertThat(account.getBalance()).isEqualByComparingTo("60.00");
        assertThat(account.getHeld()).isEqualByComparingTo("0");
        assertThat(account.available()).isEqualByComparingTo("60.00");
    }

    @Test
    void rejectsAnotherCurrency() {
        Account account = customerWith("10.00");

        assertThatThrownBy(() -> account.requireCurrency("EUR"))
                .isInstanceOfSatisfying(LedgerException.class, e -> assertThat(e.code()).isEqualTo("CURRENCY_MISMATCH"));
    }

    private static Account customerWith(String balance) {
        Account account = Account.open("alice", "USD", AccountType.CUSTOMER, NOW);
        account.credit(new BigDecimal(balance));
        return account;
    }
}
