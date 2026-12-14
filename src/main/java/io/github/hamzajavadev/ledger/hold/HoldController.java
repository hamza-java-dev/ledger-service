package io.github.hamzajavadev.ledger.hold;

import io.github.hamzajavadev.ledger.transfer.TransferResponses;
import io.github.hamzajavadev.ledger.transfer.TransferView;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/holds")
class HoldController {

    private final HoldService holds;

    HoldController(HoldService holds) {
        this.holds = holds;
    }

    @PostMapping
    ResponseEntity<HoldView> place(@Valid @RequestBody PlaceHoldRequest request) {
        HoldView hold = holds.place(request);
        return ResponseEntity.created(URI.create("/holds/" + hold.id())).body(hold);
    }

    @GetMapping("/{id}")
    HoldView get(@PathVariable UUID id) {
        return holds.get(id);
    }

    @PostMapping("/{id}/capture")
    ResponseEntity<TransferView> capture(@PathVariable UUID id, @Valid @RequestBody CaptureHoldRequest request) {
        return TransferResponses.of(holds.capture(id, request));
    }

    @PostMapping("/{id}/release")
    HoldView release(@PathVariable UUID id) {
        return holds.release(id);
    }
}
