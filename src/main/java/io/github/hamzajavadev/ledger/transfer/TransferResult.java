package io.github.hamzajavadev.ledger.transfer;

public record TransferResult(TransferView transfer, boolean replayed) {

    public static TransferResult created(Transfer transfer) {
        return new TransferResult(TransferView.from(transfer), false);
    }

    public static TransferResult replayed(Transfer transfer) {
        return new TransferResult(TransferView.from(transfer), true);
    }
}
