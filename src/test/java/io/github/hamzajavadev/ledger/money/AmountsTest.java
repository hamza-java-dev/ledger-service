package io.github.hamzajavadev.ledger.money;

import io.github.hamzajavadev.ledger.error.LedgerException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AmountsTest {

    @ParameterizedTest
    @CsvSource({
            "10.5, USD, 10.50",
            "10.500, USD, 10.50",
            "100, JPY, 100",
            "1.234, KWD, 1.234",
            "1000000000000, USD, 1000000000000.00"
    })
    void acceptsAmountsThatFitTheCurrencyAndScalesThem(BigDecimal input, String currency, String expected) {
        assertThat(Amounts.amount(input, currency)).isEqualTo(new BigDecimal(expected));
    }

    @ParameterizedTest
    @CsvSource({
            "10.005, USD",
            "1.5, JPY",
            "1.2345, KWD",
            "0, USD",
            "0.00, USD",
            "-5, USD",
            "1000000000000.01, USD"
    })
    void rejectsAmountsThatDoNotFitTheCurrency(BigDecimal input, String currency) {
        assertThatThrownBy(() -> Amounts.amount(input, currency))
                .isInstanceOfSatisfying(LedgerException.class, e -> assertThat(e.code()).isEqualTo("INVALID_AMOUNT"));
    }

    @Test
    void rejectsMissingAmount() {
        assertThatThrownBy(() -> Amounts.amount(null, "USD"))
                .isInstanceOfSatisfying(LedgerException.class, e -> assertThat(e.code()).isEqualTo("INVALID_AMOUNT"));
    }

    @Test
    void normalisesCurrencyCode() {
        assertThat(Amounts.currency(" usd ")).isEqualTo("USD");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"XYZ", "US", "XAU"})
    void rejectsUnknownCurrenciesAndOnesWithoutMinorUnits(String code) {
        assertThatThrownBy(() -> Amounts.currency(code))
                .isInstanceOfSatisfying(LedgerException.class, e -> assertThat(e.code()).isEqualTo("INVALID_CURRENCY"));
    }
}
