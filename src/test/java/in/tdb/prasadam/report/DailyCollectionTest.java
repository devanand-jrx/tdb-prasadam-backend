package in.tdb.prasadam.report;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import in.tdb.prasadam.support.IntegrationTest;
import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class DailyCollectionTest extends IntegrationTest {

    private long temple;
    private long aravana;
    private long appam;

    @BeforeEach
    void createItems() {
        temple = newTemple();
        aravana = newItem(temple, "Aravana", "100.10");
        appam = newItem(temple, "Appam", "33.33");
    }

    @Test
    void reportTotalEqualsTheSumOfItsItemsToThePaisa() {
        order(aravana, 3, appam, 1);
        order(appam, 2);

        JsonNode report = reportFor(TODAY);

        assertThat(report.get("items")).hasSize(2);
        assertItem(report.get("items").get(0), "Appam", 3, "99.99");
        assertItem(report.get("items").get(1), "Aravana", 3, "300.30");
        assertThat(report.get("totalAmount").decimalValue()).isEqualByComparingTo("400.29");
        assertThat(jdbc.queryForObject("SELECT SUM(total_amount) FROM orders WHERE temple_id = ?",
                BigDecimal.class, temple)).isEqualByComparingTo("400.29");
    }

    @Test
    void orderPlacedAtQuarterPastMidnightIstCountsOnThatDate() {
        clock.set(OffsetDateTime.parse("2027-01-05T00:15:00+05:30").toInstant());
        order(aravana, 1);

        assertThat(reportFor(LocalDate.parse("2027-01-05")).get("totalAmount").decimalValue())
                .isEqualByComparingTo("100.10");
        assertThat(reportFor(LocalDate.parse("2027-01-04")).get("items")).isEmpty();
    }

    @Test
    void lastMomentOfTheDayAndMidnightFallOnDifferentDates() {
        clock.set(OffsetDateTime.parse("2027-01-05T23:59:59.999999+05:30").toInstant());
        order(aravana, 1);
        clock.set(OffsetDateTime.parse("2027-01-06T00:00:00+05:30").toInstant());
        order(aravana, 2);

        assertItem(reportFor(LocalDate.parse("2027-01-05")).get("items").get(0), "Aravana", 1, "100.10");
        assertItem(reportFor(LocalDate.parse("2027-01-06")).get("items").get(0), "Aravana", 2, "200.20");
    }

    @Test
    void cancelledOrderIsNotCounted() {
        long cancelled = order(aravana, 5);
        order(aravana, 1);
        post("/api/orders/" + cancelled + "/cancel", null);

        JsonNode report = reportFor(TODAY);

        assertItem(report.get("items").get(0), "Aravana", 1, "100.10");
        assertThat(report.get("totalAmount").decimalValue()).isEqualByComparingTo("100.10");
    }

    @Test
    void cancellingOnALaterDayRemovesTheOrderFromTheDayItWasPlaced() {
        long order = order(aravana, 1);
        clock.set(NOW.plusDays(1).toInstant());

        post("/api/orders/" + order + "/cancel", null);

        assertThat(reportFor(TODAY).get("items")).isEmpty();
        assertThat(reportFor(TOMORROW).get("items")).isEmpty();
    }

    @Test
    void ordersKeepThePricePaidWhenTheItemPriceChangesDuringTheDay() {
        order(aravana, 1);
        put(itemsPath(temple) + "/" + aravana, itemBody("Aravana", "120", true));
        order(aravana, 1);

        assertItem(reportFor(TODAY).get("items").get(0), "Aravana", 2, "220.10");
    }

    @Test
    void dayWithoutOrdersReportsZero() {
        JsonNode report = reportFor(TODAY);

        assertThat(report.get("items")).isEmpty();
        assertThat(report.get("totalAmount").decimalValue()).isEqualByComparingTo("0");
    }

    @Test
    void dateIsRequiredAndMustBeValid() {
        assertError(get(reportPath(temple)), HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST");
        assertError(get(reportPath(temple) + "?date=2027-02-30"), HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST");
        assertError(get(reportPath(999_999) + "?date=" + TODAY), HttpStatus.NOT_FOUND, "NOT_FOUND");
    }

    @ParameterizedTest
    @ValueSource(strings = {"%2B999999999-12-31", "-999999999-01-01"})
    void dateFarOutsideTheCalendarIsABadRequest(String date) {
        ResponseEntity<JsonNode> response =
                http.getForEntity(URI.create(http.getRootUri() + reportPath(temple) + "?date=" + date), JsonNode.class);

        assertError(response, HttpStatus.BAD_REQUEST, "DATE_OUT_OF_RANGE");
    }

    private long order(long... itemIdsAndQuantities) {
        return createdId(post(ordersPath(temple), orderBody(LocalDate.parse("2027-01-20"), itemIdsAndQuantities)));
    }

    private JsonNode reportFor(LocalDate date) {
        var response = get(reportPath(temple) + "?date=" + date);
        assertStatus(response, HttpStatus.OK);
        return response.getBody();
    }

    private static String reportPath(long templeId) {
        return "/api/temples/" + templeId + "/daily-collection";
    }

    private static void assertItem(JsonNode item, String name, int quantity, String amount) {
        assertThat(item.get("name").asText()).isEqualTo(name);
        assertThat(item.get("quantity").asInt()).isEqualTo(quantity);
        assertThat(item.get("amount").decimalValue()).isEqualByComparingTo(amount);
    }
}
