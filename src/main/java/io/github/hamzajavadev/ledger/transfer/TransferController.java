package io.github.hamzajavadev.ledger.transfer;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
class TransferController {

    private final TransferService transfers;

    TransferController(TransferService transfers) {
        this.transfers = transfers;
    }

    @PostMapping("/transfers")
    ResponseEntity<TransferView> transfer(@RequestHeader("Idempotency-Key") String idempotencyKey,
                                          @Valid @RequestBody TransferRequest request) {
        return TransferResponses.of(transfers.transfer(idempotencyKey, request));
    }

    @GetMapping("/transfers/{id}")
    TransferView get(@PathVariable UUID id) {
        return transfers.get(id);
    }

    @GetMapping("/accounts/{accountId}/postings")
    Page<PostingView> statement(@PathVariable UUID accountId, Pageable pageable) {
        return transfers.statement(accountId, pageable);
    }
}
