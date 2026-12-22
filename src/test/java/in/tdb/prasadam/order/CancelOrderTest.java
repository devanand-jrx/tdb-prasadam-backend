package in.tdb.prasadam.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import in.tdb.prasadam.support.IntegrationTest;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class CancelOrderTest extends IntegrationTest {

    @Test
    void cancelledOrderFreesItsDailyLimit() {
        long temple = newTemple();
        long aravana = newLimitedItem(temple, "Aravana", 5);
        long full = createdId(post(ordersPath(temple), orderBody(TOMORROW, aravana, 5)));
        assertStatus(post(ordersPath(temple), orderBody(TOMORROW, aravana, 1)), HttpStatus.CONFLICT);

        JsonNode cancelled = cancel(full).getBody();

        assertThat(cancelled.get("status").asText()).isEqualTo("CANCELLED");
        assertStatus(post(ordersPath(temple), orderBody(TOMORROW, aravana, 5)), HttpStatus.CREATED);
        assertStatus(post(ordersPath(temple), orderBody(TOMORROW, aravana, 1)), HttpStatus.CONFLICT);
    }

    @Test
    void cancellingAgainKeepsTheFirstCancellationTime() {
        long order = newOrder();
        cancel(order);

        clock.set(NOW.plusHours(1).toInstant());
        ResponseEntity<JsonNode> again = cancel(order);

        assertStatus(again, HttpStatus.OK);
        assertThat(OffsetDateTime.parse(again.getBody().get("cancelledAt").asText())).isEqualTo(NOW);
    }

    @Test
    void simultaneousCancelsAllReportTheSameCancelledOrder() throws Exception {
        long order = newOrder();

        List<ResponseEntity<JsonNode>> responses = simultaneously(10, n -> cancel(order));

        assertThat(responses).allSatisfy(response -> {
            assertStatus(response, HttpStatus.OK);
            assertThat(response.getBody().get("status").asText()).isEqualTo("CANCELLED");
        });
    }

    @Test
    void cancellingAnUnknownOrderIsNotFound() {
        assertError(cancel(999_999), HttpStatus.NOT_FOUND, "NOT_FOUND");
    }

    private long newOrder() {
        long temple = newTemple();
        return createdId(post(ordersPath(temple), orderBody(TOMORROW, newItem(temple, "Aravana", "100"), 1)));
    }

    private ResponseEntity<JsonNode> cancel(long orderId) {
        return post("/api/orders/" + orderId + "/cancel", null);
    }
}
