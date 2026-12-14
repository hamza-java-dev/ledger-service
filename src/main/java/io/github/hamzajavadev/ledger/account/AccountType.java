package io.github.hamzajavadev.ledger.account;

public enum AccountType {
    CUSTOMER(true),
    INTERNAL(false);

    private final boolean mustStayFunded;

    AccountType(boolean mustStayFunded) {
        this.mustStayFunded = mustStayFunded;
    }

    public boolean mustStayFunded() {
        return mustStayFunded;
    }
}
