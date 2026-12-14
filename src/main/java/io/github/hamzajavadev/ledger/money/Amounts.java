package io.github.hamzajavadev.ledger.money;

import io.github.hamzajavadev.ledger.error.LedgerException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Locale;
import java.util.Optional;

public final class Amounts {

    private static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000000000");

    private Amounts() {
    }

    public static String currency(String code) {
        return Optional.ofNullable(code)
                .map(value -> value.trim().toUpperCase(Locale.ROOT))
                .flatMap(Amounts::isoCurrency)
                .filter(currency -> currency.getDefaultFractionDigits() >= 0)
                .map(Currency::getCurrencyCode)
                .orElseThrow(() -> LedgerException.invalidCurrency(code));
    }

    public static BigDecimal amount(BigDecimal value, String currency) {
        int decimals = decimals(currency);
        return Optional.ofNullable(value)
                .filter(amount -> amount.signum() > 0)
                .filter(amount -> amount.compareTo(MAX_AMOUNT) <= 0)
                .filter(amount -> amount.stripTrailingZeros().scale() <= decimals)
                .map(amount -> amount.setScale(decimals, RoundingMode.UNNECESSARY))
                .orElseThrow(() -> LedgerException.invalidAmount(value, currency, decimals));
    }

    public static BigDecimal atCurrencyScale(BigDecimal value, String currency) {
        return value.setScale(decimals(currency), RoundingMode.UNNECESSARY);
    }

    private static int decimals(String currency) {
        return Currency.getInstance(currency).getDefaultFractionDigits();
    }

    private static Optional<Currency> isoCurrency(String code) {
        try {
            return Optional.of(Currency.getInstance(code));
        } catch (IllegalArgumentException unknown) {
            return Optional.empty();
        }
    }
}
