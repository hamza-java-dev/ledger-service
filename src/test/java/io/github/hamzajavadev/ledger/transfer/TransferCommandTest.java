package io.github.hamzajavadev.ledger.transfer;

import io.github.hamzajavadev.ledger.error.LedgerException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransferCommandTest {

    private static final UUID ALICE = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID BOB = UUID.fromString("00000000-0000-0000-0000-00000000000b");

    @Test
    void sameRequestWrittenDifferentlyHasTheSameFingerprint() {
        TransferCommand plain = TransferCommand.of(ALICE, BOB, new BigDecimal("10.5"), "USD", "rent");
        TransferCommand padded = TransferCommand.of(ALICE, BOB, new BigDecimal("10.50"), "USD", "rent");

        assertThat(plain.fingerprint()).isEqualTo(padded.fingerprint());
    }

    @Test
    void differentRequestHasADifferentFingerprint() {
        TransferCommand toBob = TransferCommand.of(ALICE, BOB, new BigDecimal("10.50"), "USD", "rent");
        TransferCommand moreToBob = TransferCommand.of(ALICE, BOB, new BigDecimal("10.51"), "USD", "rent");

        assertThat(toBob.fingerprint()).isNotEqualTo(moreToBob.fingerprint());
    }

    @Test
    void rejectsTransferToTheSameAccount() {
        assertThatThrownBy(() -> TransferCommand.of(ALICE, ALICE, BigDecimal.TEN, "USD", null))
                .isInstanceOfSatisfying(LedgerException.class, e -> assertThat(e.code()).isEqualTo("SAME_ACCOUNT"));
    }

    @Test
    void requestIsValidatedBeforeItBecomesACommand() {
        TransferRequest request = new TransferRequest(ALICE, BOB, new BigDecimal("10.005"), "usd", null);

        assertThatThrownBy(() -> TransferCommand.from(request))
                .isInstanceOfSatisfying(LedgerException.class, e -> assertThat(e.code()).isEqualTo("INVALID_AMOUNT"));
    }
}
