package io.github.hamzajavadev.ledger;

import io.github.hamzajavadev.ledger.account.AccountView;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static io.github.hamzajavadev.ledger.LedgerClient.newKey;
import static io.github.hamzajavadev.ledger.account.AccountType.CUSTOMER;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class ConcurrentTransfersIT {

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
    void parallelSpendingNeverOverdrawsAnAccount() throws Exception {
        AccountView alice = ledger.fundedCustomer("USD", "100.00");
        AccountView bob = ledger.open("USD", CUSTOMER);

        List<HttpStatusCode> results = runAtOnce(20,
                i -> ledger.transfer(newKey(), alice.id(), bob.id(), "10.00", "USD").getStatusCode());

        assertThat(countBy(results)).containsEntry(HttpStatus.CREATED, 10L)
                .containsEntry(HttpStatus.UNPROCESSABLE_ENTITY, 10L);
        assertThat(ledger.account(alice.id()).balance()).isEqualByComparingTo("0");
        assertThat(ledger.account(bob.id()).balance()).isEqualByComparingTo("100.00");
    }

    @Test
    void transfersInOppositeDirectionsDoNotDeadlock() throws Exception {
        AccountView alice = ledger.fundedCustomer("USD", "1000.00");
        AccountView bob = ledger.fundedCustomer("USD", "1000.00");

        List<HttpStatusCode> results = runAtOnce(20, i -> i % 2 == 0
                ? ledger.transfer(newKey(), alice.id(), bob.id(), "1.00", "USD").getStatusCode()
                : ledger.transfer(newKey(), bob.id(), alice.id(), "1.00", "USD").getStatusCode());

        assertThat(results).containsOnly(HttpStatus.CREATED);
        assertThat(ledger.account(alice.id()).balance()).isEqualByComparingTo("1000.00");
        assertThat(ledger.account(bob.id()).balance()).isEqualByComparingTo("1000.00");
    }

    @Test
    void parallelRetriesOfOneRequestPostItOnce() throws Exception {
        AccountView alice = ledger.fundedCustomer("USD", "100.00");
        AccountView bob = ledger.open("USD", CUSTOMER);
        String key = newKey();

        List<HttpStatusCode> results = runAtOnce(8,
                i -> ledger.transfer(key, alice.id(), bob.id(), "25.00", "USD").getStatusCode());

        assertThat(countBy(results)).containsEntry(HttpStatus.CREATED, 1L).containsEntry(HttpStatus.OK, 7L);
        assertThat(ledger.account(alice.id()).balance()).isEqualByComparingTo("75.00");
    }

    private static <T> List<T> runAtOnce(int tasks, IntFunction<T> task) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(tasks)) {
            List<Future<T>> futures = IntStream.range(0, tasks)
                    .mapToObj(i -> pool.submit(() -> {
                        start.await();
                        return task.apply(i);
                    }))
                    .toList();
            start.countDown();
            return futures.stream().map(ConcurrentTransfersIT::join).toList();
        }
    }

    private static <T> T join(Future<T> future) {
        try {
            return future.get();
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }

    private static Map<HttpStatusCode, Long> countBy(List<HttpStatusCode> results) {
        return results.stream().collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
    }
}
