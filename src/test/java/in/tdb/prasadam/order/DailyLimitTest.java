package in.tdb.prasadam.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import in.tdb.prasadam.support.IntegrationTest;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class DailyLimitTest extends IntegrationTest {

    private long temple;

    @BeforeEach
    void createTemple() {
        temple = newTemple();
    }

    @Test
    void withLimitFiveAndFourOrderedAnOrderForTwoIsRejectedAndForOneSucceeds() {
        long aravana = newLimitedItem(temple, "Aravana", 5);
        assertStatus(order(TOMORROW, aravana, 4), HttpStatus.CREATED);

        assertError(order(TOMORROW, aravana, 2), HttpStatus.CONFLICT, "DAILY_LIMIT_EXCEEDED");
        assertStatus(order(TOMORROW, aravana, 1), HttpStatus.CREATED);
        assertThat(orderedFor(aravana, TOMORROW)).isEqualTo(5);
    }

    @Test
    void twentySimultaneousOrdersAgainstLimitFiveGiveExactlyFiveSuccesses() throws Exception {
        long aravana = newLimitedItem(temple, "Aravana", 5);

        List<ResponseEntity<JsonNode>> responses = simultaneously(20, n -> order(TOMORROW, aravana, 1));

        assertThat(countWith(responses, HttpStatus.CREATED)).isEqualTo(5);
        assertThat(countWith(responses, HttpStatus.CONFLICT)).isEqualTo(15);
        assertThat(orderedFor(aravana, TOMORROW)).isEqualTo(5);
    }

    @Test
    void simultaneousOrdersListingItemsInOppositeOrderDoNotDeadlock() throws Exception {
        long aravana = newLimitedItem(temple, "Aravana", 20);
        long appam = newLimitedItem(temple, "Appam", 20);

        List<ResponseEntity<JsonNode>> responses = simultaneously(20, n -> n % 2 == 0
                ? order(TOMORROW, aravana, 1, appam, 1)
                : order(TOMORROW, appam, 1, aravana, 1));

        assertThat(responses).allSatisfy(response -> assertStatus(response, HttpStatus.CREATED));
    }

    @Test
    void eachCollectionDateHasItsOwnLimit() {
        long aravana = newLimitedItem(temple, "Aravana", 5);

        assertStatus(order(TOMORROW, aravana, 5), HttpStatus.CREATED);
        assertStatus(order(TOMORROW.plusDays(1), aravana, 5), HttpStatus.CREATED);
    }

    @Test
    void oneItemOverItsLimitRejectsTheWholeOrder() {
        long aravana = newLimitedItem(temple, "Aravana", 5);
        long appam = newItem(temple, "Appam", "50");

        assertError(order(TOMORROW, appam, 1, aravana, 6), HttpStatus.CONFLICT, "DAILY_LIMIT_EXCEEDED");
        assertThat(orderedFor(appam, TOMORROW)).isZero();
    }

    @Test
    void itemWithoutALimitIsUnlimited() {
        long appam = newItem(temple, "Appam", "50");

        assertStatus(order(TOMORROW, appam, 1000), HttpStatus.CREATED);
        assertStatus(order(TOMORROW, appam, 1000), HttpStatus.CREATED);
    }

    @Test
    void limitCannotBeLoweredBelowWhatIsAlreadyOrdered() {
        long aravana = newLimitedItem(temple, "Aravana", 5);
        order(TOMORROW, aravana, 4);

        assertError(setLimit(aravana, 3), HttpStatus.CONFLICT, "DAILY_LIMIT_BELOW_ORDERS");
        assertStatus(setLimit(aravana, 4), HttpStatus.OK);
        assertStatus(setLimit(aravana, null), HttpStatus.OK);
    }

    @Test
    void loweringTheLimitWhileOrdersArriveNeverLeavesMoreOrderedThanTheLimit() throws Exception {
        for (int round = 0; round < 10; round++) {
            LocalDate collectionDate = TOMORROW.plusDays(round);
            String name = "Payasam " + round;
            long payasam = newLimitedItem(temple, name, 20);

            simultaneously(10, n -> n == 5
                    ? put(itemsPath(temple) + "/" + payasam, limitedItemBody(name, 5))
                    : order(collectionDate, payasam, 1));

            int limit = jdbc.queryForObject("SELECT daily_limit FROM items WHERE id = ?", Integer.class, payasam);
            assertThat(orderedFor(payasam, collectionDate)).isLessThanOrEqualTo(limit);
        }
    }

    @Test
    void limitMustBeAtLeastOne() {
        assertError(post(itemsPath(temple), limitedItemBody("Aravana", 0)), HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
    }

    private ResponseEntity<JsonNode> order(LocalDate collectionDate, long... itemIdsAndQuantities) {
        return post(ordersPath(temple), orderBody(collectionDate, itemIdsAndQuantities));
    }

    private ResponseEntity<JsonNode> setLimit(long itemId, Integer dailyLimit) {
        return put(itemsPath(temple) + "/" + itemId, limitedItemBody("Aravana", dailyLimit));
    }

    private static long countWith(List<ResponseEntity<JsonNode>> responses, HttpStatus status) {
        return responses.stream().filter(response -> response.getStatusCode() == status).count();
    }

    private int orderedFor(long itemId, LocalDate collectionDate) {
        return jdbc.queryForObject("""
                SELECT COALESCE(SUM(l.quantity), 0) FROM order_lines l JOIN orders o ON o.id = l.order_id
                WHERE l.item_id = ? AND o.collection_date = ?
                """, Integer.class, itemId, collectionDate);
    }
}
