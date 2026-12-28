package com.flashsale.inventory.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.flashsale.common.web.Headers;
import com.flashsale.inventory.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * End to end over REAL HTTP: 1000 buyers hit the running Tomcat at the same moment for 100 units.
 * Everything is real: network, Tomcat threads, JSON, Spring MVC, Redis Lua, Postgres.
 *
 * <p>Like a gateway / load balancer in production, the client uses at most {@value #CONNECTIONS}
 * connections to the service; the other buyers queue for one. (1000 raw TCP connects at the same
 * instant overflow the operating system's connection queue and get refused, which is the
 * gateway's job to prevent, not this service's.)
 */
class HttpFlashSaleRaceTest extends IntegrationTest {

    private static final int CONNECTIONS = 200;

    @LocalServerPort
    private int port;

    private final Semaphore connectionPool = new Semaphore(CONNECTIONS);

    private final HttpClient http =
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    private HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
        return http.send(request.timeout(Duration.ofSeconds(30)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    @Test
    void thousandBuyersOverHttpHundredUnitsZeroOversell() throws Exception {
        UUID sale = UUID.randomUUID();
        HttpResponse<String> registered = send(HttpRequest.newBuilder(uri("/api/v1/inventory/sales"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        "{\"saleId\":\"%s\",\"totalStock\":100,\"perCustomerLimit\":1}".formatted(sale))));
        assertThat(registered.statusCode()).isEqualTo(201);

        CountDownLatch gate = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        try (ExecutorService buyers = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 1000; i++) {
                String user = "buyer-" + i;
                results.add(buyers.submit(() -> {
                    gate.await();
                    connectionPool.acquire();
                    try {
                        return send(HttpRequest.newBuilder(uri("/api/v1/inventory/sales/" + sale + "/reservations"))
                                        .header("Content-Type", "application/json")
                                        .header(Headers.USER_ID, user)
                                        .POST(HttpRequest.BodyPublishers.ofString("{\"quantity\":1}")))
                                .statusCode();
                    } finally {
                        connectionPool.release();
                    }
                }));
            }
            gate.countDown(); // the sale opens
        }

        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> f : results) {
            statuses.add(f.get());
        }
        Map<Integer, Long> byStatus =
                statuses.stream().collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        assertThat(byStatus).containsEntry(201, 100L).containsEntry(409, 900L).hasSize(2);

        String stock = send(HttpRequest.newBuilder(uri("/api/v1/inventory/sales/" + sale))
                        .GET())
                .body();
        assertThat((Integer) JsonPath.read(stock, "$.available")).isZero();
    }
}
