package in.tdb.prasadam.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import in.tdb.prasadam.support.IntegrationTest;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

class PlaceOrderTest extends IntegrationTest {

    private long temple;
    private long aravana;
    private long appam;

    @BeforeEach
    void createItems() {
        temple = newTemple();
        aravana = newItem(temple, "Aravana", "100");
        appam = newItem(temple, "Appam", "50");
    }

    @Test
    void orderForTwoAravanaAtHundredAndOneAppamAtFiftyTotals250() {
        Map<String, Object> body = orderBody(TOMORROW, aravana, 2, appam, 1);
        body.put("totalAmount", 1);

        long id = createdId(post(ordersPath(temple), body));

        JsonNode order = get("/api/orders/" + id).getBody();
        assertThat(order.get("totalAmount").decimalValue()).isEqualByComparingTo("250");
        assertThat(order.get("devoteeName").asText()).isEqualTo("Meera");
        assertThat(order.get("phone").asText()).isEqualTo(PHONE);
        assertThat(order.get("counter").asText()).isEqualTo("Pamba");
        assertThat(order.get("collectionDate").asText()).isEqualTo(TOMORROW.toString());
        assertThat(order.get("status").asText()).isEqualTo("PLACED");
        assertThat(OffsetDateTime.parse(order.get("placedAt").asText())).isEqualTo(NOW);
        assertThat(order.get("items")).hasSize(2);
        assertThat(order.get("items").get(0).get("lineTotal").decimalValue()).isEqualByComparingTo("200");
    }

    @Test
    void orderForAnInactiveItemIsRejected() {
        put(itemsPath(temple) + "/" + appam, itemBody("Appam", "50", false));

        assertError(place(orderBody(TOMORROW, aravana, 1, appam, 1)), HttpStatus.UNPROCESSABLE_ENTITY, "ITEM_INACTIVE");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM orders WHERE temple_id = ?", Integer.class, temple)).isZero();
    }

    @Test
    void laterPriceChangeLeavesAnExistingOrderUntouched() {
        long id = createdId(place(orderBody(TOMORROW, aravana, 2)));

        put(itemsPath(temple) + "/" + aravana, itemBody("Aravana", "999", true));

        assertThat(get("/api/orders/" + id).getBody().get("totalAmount").decimalValue()).isEqualByComparingTo("200");
    }

    @Test
    void placedAtIsTheSameWhenPlacedAndWhenReadBack() {
        clock.set(NOW.toInstant().plusNanos(809_925_900));

        JsonNode placed = place(orderBody(TOMORROW, aravana, 1)).getBody();

        JsonNode readBack = get("/api/orders/" + placed.get("id").asLong()).getBody();
        assertThat(placed.get("placedAt")).isEqualTo(readBack.get("placedAt"));
    }

    @Test
    void anotherTemplesItemIsRejected() {
        long elsewhere = newItem(newTemple(), "Payasam", "80");

        assertError(place(orderBody(TOMORROW, elsewhere, 1)), HttpStatus.UNPROCESSABLE_ENTITY, "ITEM_NOT_AVAILABLE");
    }

    @Test
    void sameItemOnTwoLinesIsRejected() {
        assertError(place(orderBody(TOMORROW, aravana, 1, aravana, 2)), HttpStatus.BAD_REQUEST, "DUPLICATE_ITEM");
    }

    @Test
    void collectionDateMayBeTodayInIstButNotEarlier() {
        clock.set(OffsetDateTime.parse("2027-01-04T00:10:00+05:30").toInstant());

        assertStatus(place(orderBody(TODAY, aravana, 1)), HttpStatus.CREATED);
        assertError(place(orderBody(TODAY.minusDays(1), aravana, 1)), HttpStatus.BAD_REQUEST, "COLLECTION_DATE_PAST");
    }

    @ParameterizedTest
    @CsvSource({"devoteeName,' '", "phone,12345", "phone,98470123456", "counter,''", "collectionDate,"})
    void invalidFieldIsNamedInTheError(String field, String value) {
        Map<String, Object> body = orderBody(TOMORROW, aravana, 1);
        body.put(field, value);

        assertInvalidField(place(body), "VALIDATION_FAILED", field);
    }

    @Test
    void orderNeedsAtLeastOneItemWithAPositiveWholeQuantity() {
        assertInvalidField(place(orderBody(TOMORROW)), "VALIDATION_FAILED", "items");
        assertInvalidField(place(orderBody(TOMORROW, aravana, 0)), "VALIDATION_FAILED", "items[0].quantity");

        Map<String, Object> fractional = orderBody(TOMORROW);
        fractional.put("items", List.of(Map.of("itemId", aravana, "quantity", 1.5)));
        assertInvalidField(place(fractional), "MALFORMED_REQUEST", "items[0].quantity");
    }

    @Test
    void malformedRequestsUseTheSameErrorFormat() {
        Map<String, Object> badDate = orderBody(TOMORROW, aravana, 1);
        badDate.put("collectionDate", "2027-02-30");
        assertInvalidField(place(badDate), "MALFORMED_REQUEST", "collectionDate");

        assertError(get("/api/orders/abc"), HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST");
        assertError(get("/api/orders/999999"), HttpStatus.NOT_FOUND, "NOT_FOUND");
        assertError(post(ordersPath(999_999), orderBody(TOMORROW, aravana, 1)), HttpStatus.NOT_FOUND, "NOT_FOUND");

        HttpHeaders plainText = new HttpHeaders();
        plainText.setContentType(MediaType.TEXT_PLAIN);
        assertError(http.exchange(ordersPath(temple), HttpMethod.POST, new HttpEntity<>("hello", plainText),
                JsonNode.class), HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_MEDIA_TYPE");
    }

    private ResponseEntity<JsonNode> place(Map<String, Object> body) {
        return post(ordersPath(temple), body);
    }

    private static void assertInvalidField(ResponseEntity<JsonNode> response, String code, String field) {
        assertError(response, HttpStatus.BAD_REQUEST, code);
        assertThat(response.getBody().get("fieldErrors").get(0).get("field").asText()).isEqualTo(field);
    }
}
