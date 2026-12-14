package io.github.hamzajavadev.ledger;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.hamzajavadev.ledger.account.AccountView;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static io.github.hamzajavadev.ledger.LedgerClient.newKey;
import static io.github.hamzajavadev.ledger.account.AccountType.CUSTOMER;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class LedgerFlowIT {

    @Autowired
    private TestRestTemplate http;

    private LedgerClient ledger;

    @BeforeEach
    void setUp() {
        ledger = new LedgerClient(http);
    }

    @AfterEach
    void ledgerStaysBalanced() {
        assertThat(ledger.reconciliation().balanced()).isTrue();
    }

    @Test
    void transferMovesMoneyBetweenAccounts() {
        AccountView alice = ledger.fundedCustomer("USD", "100.00");
        AccountView bob = ledger.open("USD", CUSTOMER);

        ResponseEntity<JsonNode> response = ledger.transfer(newKey(), alice.id(), bob.id(), "30.25", "USD");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().get("amount").decimalValue()).isEqualByComparingTo("30.25");
        assertThat(ledger.account(alice.id()).balance()).isEqualByComparingTo("69.75");
        assertThat(ledger.account(bob.id()).balance()).isEqualByComparingTo("30.25");
    }

    @Test
    void retryWithTheSameKeyReturnsTheFirstTransferAndMovesMoneyOnce() {
        AccountView alice = ledger.fundedCustomer("USD", "100.00");
        AccountView bob = ledger.open("USD", CUSTOMER);
        String key = newKey();

        ResponseEntity<JsonNode> first = ledger.transfer(key, alice.id(), bob.id(), "10.00", "USD");
        ResponseEntity<JsonNode> retry = ledger.transfer(key, alice.id(), bob.id(), "10.00", "USD");

        assertThat(first.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(retry.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(retry.getHeaders().getFirst("Idempotent-Replayed")).isEqualTo("true");
        assertThat(retry.getBody().get("id")).isEqualTo(first.getBody().get("id"));
        assertThat(ledger.account(alice.id()).balance()).isEqualByComparingTo("90.00");
    }

    @Test
    void sameKeyForADifferentRequestIsRejected() {
        AccountView alice = ledger.fundedCustomer("USD", "100.00");
        AccountView bob = ledger.open("USD", CUSTOMER);
        String key = newKey();
        ledger.transfer(key, alice.id(), bob.id(), "10.00", "USD");

        ResponseEntity<JsonNode> reused = ledger.transfer(key, alice.id(), bob.id(), "20.00", "USD");

        assertThat(reused.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(reused.getBody().get("code").asText()).isEqualTo("IDEMPOTENCY_KEY_REUSED");
        assertThat(ledger.account(alice.id()).balance()).isEqualByComparingTo("90.00");
    }

    @Test
    void customerAccountCannotBeOverdrawn() {
        AccountView alice = ledger.fundedCustomer("USD", "50.00");
        AccountView bob = ledger.open("USD", CUSTOMER);

        ResponseEntity<JsonNode> response = ledger.transfer(newKey(), alice.id(), bob.id(), "50.01", "USD");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(response.getBody().get("code").asText()).isEqualTo("INSUFFICIENT_FUNDS");
        assertThat(ledger.account(alice.id()).balance()).isEqualByComparingTo("50.00");
        assertThat(ledger.account(bob.id()).balance()).isEqualByComparingTo("0");
    }

    @Test
    void transferInAnotherCurrencyIsRejected() {
        AccountView euros = ledger.fundedCustomer("EUR", "100.00");
        AccountView dollars = ledger.open("USD", CUSTOMER);

        ResponseEntity<JsonNode> response = ledger.transfer(newKey(), euros.id(), dollars.id(), "10.00", "USD");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(response.getBody().get("code").asText()).isEqualTo("CURRENCY_MISMATCH");
        assertThat(ledger.account(euros.id()).balance()).isEqualByComparingTo("100.00");
    }

    @ParameterizedTest
    @CsvSource({"10.005, USD", "1.5, JPY", "0, USD", "-1, USD"})
    void amountsThatDoNotFitTheCurrencyAreRejected(String amount, String currency) {
        ResponseEntity<JsonNode> response =
                ledger.transfer(newKey(), UUID.randomUUID(), UUID.randomUUID(), amount, currency);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().get("code").asText()).isEqualTo("INVALID_AMOUNT");
    }

    @Test
    void transferWithoutAnIdempotencyKeyIsRejected() {
        Map<String, Object> body = Map.of(
                "debitAccountId", UUID.randomUUID(),
                "creditAccountId", UUID.randomUUID(),
                "amount", BigDecimal.TEN,
                "currency", "USD");

        assertThat(ledger.post("/transfers", body).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void holdReservesFundsUntilItIsCaptured() {
        AccountView alice = ledger.fundedCustomer("USD", "100.00");
        AccountView merchant = ledger.open("USD", CUSTOMER);

        String holdId = ledger.post("/holds", Map.of("accountId", alice.id(), "amount", "40.00", "currency", "USD"))
                .getBody().get("id").asText();
        AccountView held = ledger.account(alice.id());
        assertThat(held.balance()).isEqualByComparingTo("100.00");
        assertThat(held.available()).isEqualByComparingTo("60.00");
        assertThat(ledger.transfer(newKey(), alice.id(), merchant.id(), "70.00", "USD").getStatusCode())
                .isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);

        ResponseEntity<JsonNode> capture =
                ledger.post("/holds/" + holdId + "/capture", Map.of("creditAccountId", merchant.id()));
        ResponseEntity<JsonNode> captureAgain =
                ledger.post("/holds/" + holdId + "/capture", Map.of("creditAccountId", merchant.id()));

        assertThat(capture.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(captureAgain.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(captureAgain.getBody().get("id")).isEqualTo(capture.getBody().get("id"));
        AccountView captured = ledger.account(alice.id());
        assertThat(captured.balance()).isEqualByComparingTo("60.00");
        assertThat(captured.held()).isEqualByComparingTo("0");
        assertThat(ledger.account(merchant.id()).balance()).isEqualByComparingTo("40.00");
        assertThat(ledger.get("/holds/{id}", holdId).getBody().get("status").asText()).isEqualTo("CAPTURED");
    }

    @Test
    void releasedHoldReturnsTheFundsAndCannotBeCaptured() {
        AccountView alice = ledger.fundedCustomer("USD", "100.00");
        AccountView merchant = ledger.open("USD", CUSTOMER);
        String holdId = ledger.post("/holds", Map.of("accountId", alice.id(), "amount", "25.00", "currency", "USD"))
                .getBody().get("id").asText();

        ResponseEntity<JsonNode> release = ledger.post("/holds/" + holdId + "/release", Map.of());
        ResponseEntity<JsonNode> releaseAgain = ledger.post("/holds/" + holdId + "/release", Map.of());
        ResponseEntity<JsonNode> capture =
                ledger.post("/holds/" + holdId + "/capture", Map.of("creditAccountId", merchant.id()));

        assertThat(release.getBody().get("status").asText()).isEqualTo("RELEASED");
        assertThat(releaseAgain.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(capture.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(capture.getBody().get("code").asText()).isEqualTo("HOLD_NOT_ACTIVE");
        assertThat(ledger.account(alice.id()).available()).isEqualByComparingTo("100.00");
        assertThat(ledger.account(merchant.id()).balance()).isEqualByComparingTo("0");
    }

    @Test
    void statementListsPostingsNewestFirst() {
        AccountView alice = ledger.fundedCustomer("USD", "100.00");
        AccountView bob = ledger.open("USD", CUSTOMER);
        ledger.transfer(newKey(), alice.id(), bob.id(), "5.00", "USD");
        ledger.transfer(newKey(), alice.id(), bob.id(), "7.00", "USD");

        JsonNode statement = ledger.get("/accounts/{id}/postings", alice.id()).getBody();

        assertThat(statement.get("content")).hasSize(3);
        assertThat(statement.get("content").get(0).get("amount").decimalValue()).isEqualByComparingTo("-7.00");
        assertThat(statement.get("content").get(2).get("amount").decimalValue()).isEqualByComparingTo("100.00");
    }
}
