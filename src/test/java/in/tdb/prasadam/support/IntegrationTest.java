package in.tdb.prasadam.support;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntFunction;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(IntegrationTest.ClockConfig.class)
public abstract class IntegrationTest {

    protected static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    protected static final OffsetDateTime NOW = OffsetDateTime.parse("2027-01-04T08:00:00+05:30");
    protected static final LocalDate TODAY = NOW.toLocalDate();
    protected static final LocalDate TOMORROW = TODAY.plusDays(1);
    protected static final String PHONE = "9847012345";

    private static final AtomicInteger TEMPLES_USED = new AtomicInteger();

    @Autowired
    protected TestRestTemplate http;

    @Autowired
    protected MutableClock clock;

    @Autowired
    protected JdbcTemplate jdbc;

    @TestConfiguration
    static class ClockConfig {
        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(NOW.toInstant(), IST);
        }
    }

    @BeforeEach
    void resetClock() {
        clock.set(NOW.toInstant());
    }

    protected long newTemple() {
        String name = "Test temple " + TEMPLES_USED.incrementAndGet();
        jdbc.update("INSERT INTO temples (name) VALUES (?)", name);
        return jdbc.queryForObject("SELECT id FROM temples WHERE name = ?", Long.class, name);
    }

    protected long newItem(long templeId, String name, String price) {
        return createdId(post(itemsPath(templeId), itemBody(name, price, true)));
    }

    protected long newLimitedItem(long templeId, String name, int dailyLimit) {
        return createdId(post(itemsPath(templeId), limitedItemBody(name, dailyLimit)));
    }

    protected static Map<String, Object> limitedItemBody(String name, Integer dailyLimit) {
        Map<String, Object> body = itemBody(name, "100", true);
        body.put("dailyLimit", dailyLimit);
        return body;
    }

    protected static Map<String, Object> itemBody(String name, Object price, boolean active) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("price", price);
        body.put("active", active);
        return body;
    }

    protected static Map<String, Object> orderBody(LocalDate collectionDate, long... itemIdsAndQuantities) {
        List<Map<String, Object>> lines = new ArrayList<>();
        for (int i = 0; i < itemIdsAndQuantities.length; i += 2) {
            lines.add(Map.of("itemId", itemIdsAndQuantities[i], "quantity", itemIdsAndQuantities[i + 1]));
        }
        Map<String, Object> body = new HashMap<>();
        body.put("devoteeName", "Meera");
        body.put("phone", PHONE);
        body.put("counter", "Pamba");
        body.put("collectionDate", collectionDate.toString());
        body.put("items", lines);
        return body;
    }

    protected static String itemsPath(long templeId) {
        return "/api/temples/" + templeId + "/items";
    }

    protected static String ordersPath(long templeId) {
        return "/api/temples/" + templeId + "/orders";
    }

    protected ResponseEntity<JsonNode> post(String path, Object body) {
        return http.postForEntity(path, body, JsonNode.class);
    }

    protected ResponseEntity<JsonNode> put(String path, Object body) {
        return http.exchange(path, HttpMethod.PUT, new HttpEntity<>(body), JsonNode.class);
    }

    protected ResponseEntity<JsonNode> get(String path) {
        return http.getForEntity(path, JsonNode.class);
    }

    protected static List<ResponseEntity<JsonNode>> simultaneously(
            int requests, IntFunction<ResponseEntity<JsonNode>> call) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(requests)) {
            List<Future<ResponseEntity<JsonNode>>> pending = new ArrayList<>();
            for (int i = 0; i < requests; i++) {
                int number = i;
                pending.add(pool.submit(() -> {
                    start.await();
                    return call.apply(number);
                }));
            }
            start.countDown();
            List<ResponseEntity<JsonNode>> responses = new ArrayList<>();
            for (Future<ResponseEntity<JsonNode>> response : pending) {
                responses.add(response.get(30, TimeUnit.SECONDS));
            }
            return responses;
        }
    }

    protected static long createdId(ResponseEntity<JsonNode> response) {
        assertStatus(response, HttpStatus.CREATED);
        return response.getBody().get("id").asLong();
    }

    protected static void assertStatus(ResponseEntity<JsonNode> response, HttpStatus expected) {
        assertThat(response.getStatusCode()).as("%s", response.getBody()).isEqualTo(expected);
    }

    protected static void assertError(ResponseEntity<JsonNode> response, HttpStatus status, String code) {
        assertStatus(response, status);
        assertThat(response.getBody().get("status").asInt()).isEqualTo(status.value());
        assertThat(response.getBody().get("code").asText()).isEqualTo(code);
        assertThat(response.getBody().get("message").asText()).isNotBlank();
        assertThat(response.getBody().get("path").asText()).startsWith("/api/");
    }
}
