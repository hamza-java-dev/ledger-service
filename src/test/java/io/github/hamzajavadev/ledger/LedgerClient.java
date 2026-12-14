package io.github.hamzajavadev.ledger;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.hamzajavadev.ledger.account.AccountType;
import io.github.hamzajavadev.ledger.account.AccountView;
import io.github.hamzajavadev.ledger.reconciliation.ReconciliationReport;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class LedgerClient {

    private final TestRestTemplate http;

    LedgerClient(TestRestTemplate http) {
        this.http = http;
    }

    static String newKey() {
        return UUID.randomUUID().toString();
    }

    AccountView open(String currency, AccountType type) {
        Map<String, Object> body = Map.of("name", type + " " + UUID.randomUUID(), "currency", currency, "type", type);
        return http.postForObject("/accounts", body, AccountView.class);
    }

    AccountView fundedCustomer(String currency, String amount) {
        AccountView customer = open(currency, AccountType.CUSTOMER);
        AccountView funding = open(currency, AccountType.INTERNAL);
        assertThat(transfer(newKey(), funding.id(), customer.id(), amount, currency).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
        return account(customer.id());
    }

    AccountView account(UUID id) {
        return http.getForObject("/accounts/{id}", AccountView.class, id);
    }

    ResponseEntity<JsonNode> transfer(String key, UUID debitAccountId, UUID creditAccountId,
                                      String amount, String currency) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Idempotency-Key", key);
        Map<String, Object> body = Map.of(
                "debitAccountId", debitAccountId,
                "creditAccountId", creditAccountId,
                "amount", new BigDecimal(amount),
                "currency", currency);
        return http.exchange("/transfers", HttpMethod.POST, new HttpEntity<>(body, headers), JsonNode.class);
    }

    ResponseEntity<JsonNode> post(String path, Object body) {
        return http.postForEntity(path, body, JsonNode.class);
    }

    ResponseEntity<JsonNode> get(String path, Object... variables) {
        return http.getForEntity(path, JsonNode.class, variables);
    }

    ReconciliationReport reconciliation() {
        return http.getForObject("/reconciliation", ReconciliationReport.class);
    }
}
