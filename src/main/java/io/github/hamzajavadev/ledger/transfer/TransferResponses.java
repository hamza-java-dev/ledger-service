package io.github.hamzajavadev.ledger.transfer;

import org.springframework.http.ResponseEntity;

import java.net.URI;

public final class TransferResponses {

    public static final String IDEMPOTENT_REPLAYED = "Idempotent-Replayed";

    private TransferResponses() {
    }

    public static ResponseEntity<TransferView> of(TransferResult result) {
        return result.replayed()
                ? ResponseEntity.ok().header(IDEMPOTENT_REPLAYED, "true").body(result.transfer())
                : ResponseEntity.created(URI.create("/transfers/" + result.transfer().id())).body(result.transfer());
    }
}
