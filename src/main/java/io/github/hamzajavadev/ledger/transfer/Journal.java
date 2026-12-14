package io.github.hamzajavadev.ledger.transfer;

import io.github.hamzajavadev.ledger.error.LedgerException;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;

@Component
public class Journal {

    private final TransferRepository transfers;
    private final EntityManager entityManager;
    private final Clock clock;

    public Journal(TransferRepository transfers, EntityManager entityManager, Clock clock) {
        this.transfers = transfers;
        this.entityManager = entityManager;
        this.clock = clock;
    }

    public Optional<Transfer> replay(String idempotencyKey, TransferCommand command) {
        String fingerprint = command.fingerprint();
        return transfers.findByIdempotencyKey(idempotencyKey)
                .map(existing -> Optional.of(existing)
                        .filter(transfer -> transfer.getRequestHash().equals(fingerprint))
                        .orElseThrow(() -> LedgerException.idempotencyKeyReused(idempotencyKey)));
    }

    public Transfer record(String idempotencyKey, TransferCommand command, UUID holdId) {
        Transfer transfer = Transfer.of(idempotencyKey, command, holdId, clock.instant());
        entityManager.persist(transfer);
        entityManager.persist(Posting.debit(transfer));
        entityManager.persist(Posting.credit(transfer));
        return transfer;
    }
}
