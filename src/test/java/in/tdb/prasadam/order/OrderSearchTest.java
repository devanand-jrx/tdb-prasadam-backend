package in.tdb.prasadam.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import in.tdb.prasadam.support.IntegrationTest;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.hibernate.cfg.AvailableSettings;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.autoconfigure.orm.jpa.HibernatePropertiesCustomizer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatus;

class OrderSearchTest extends IntegrationTest {

    private static final String OTHER_PHONE = "9447000001";
    private static final Pattern SCAN_COUNT = Pattern.compile("scanCount: (\\d+)");

    private static final AtomicReference<String> lastOrderQuery = new AtomicReference<>();

    private long temple;
    private long aravana;

    @TestConfiguration
    static class CaptureOrderQuery {
        @Bean
        HibernatePropertiesCustomizer orderQueryCapture() {
            StatementInspector capture = sql -> {
                if (sql.contains("from orders")) {
                    lastOrderQuery.set(sql);
                }
                return sql;
            };
            return properties -> properties.put(AvailableSettings.STATEMENT_INSPECTOR, capture);
        }
    }

    @BeforeEach
    void createItem() {
        temple = newTemple();
        aravana = newItem(temple, "Aravana", "100");
    }

    @Test
    void searchingByPhoneReturnsOnlyThatDevoteesOrders() {
        long mine = place(PHONE, TOMORROW);
        place(OTHER_PHONE, TOMORROW);
        long mineLater = place(PHONE, TOMORROW.plusDays(1));

        assertThat(ids(search("?phone=" + PHONE))).containsExactly(mineLater, mine);
    }

    @Test
    void pageTwoContinuesFromPageOneWithoutRepeatsOrGapsWhileOrdersArrive() {
        List<Long> placed = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            placed.addFirst(place(PHONE, TOMORROW));
        }

        JsonNode pageOne = search("?size=2");
        place(PHONE, TOMORROW);
        JsonNode pageTwo = search("?size=2&cursor=" + pageOne.get("nextCursor").asLong());
        JsonNode pageThree = search("?size=2&cursor=" + pageTwo.get("nextCursor").asLong());

        List<Long> seen = new ArrayList<>(ids(pageOne));
        seen.addAll(ids(pageTwo));
        seen.addAll(ids(pageThree));
        assertThat(seen).containsExactlyElementsOf(placed);
        assertThat(pageThree.get("nextCursor").isNull()).isTrue();
    }

    @Test
    void lastPageThatIsExactlyFullHasNoNextCursor() {
        place(PHONE, TOMORROW);
        place(PHONE, TOMORROW);

        assertThat(search("?size=2").get("nextCursor").isNull()).isTrue();
    }

    @Test
    void collectionDateAndStatusFiltersCombine() {
        long wanted = place(PHONE, TOMORROW);
        long cancelled = place(PHONE, TOMORROW);
        long otherDay = place(PHONE, TOMORROW.plusDays(1));
        jdbc.update("UPDATE orders SET status = 'CANCELLED' WHERE id = ?", cancelled);

        assertThat(ids(search("?collectionDate=" + TOMORROW))).containsExactly(cancelled, wanted);
        assertThat(ids(search("?status=PLACED"))).containsExactly(otherDay, wanted);
        assertThat(ids(search("?collectionDate=" + TOMORROW + "&status=PLACED"))).containsExactly(wanted);
    }

    @Test
    void anotherTemplesOrdersAreNeverListed() {
        place(PHONE, TOMORROW);

        JsonNode page = get(ordersPath(newTemple()) + "?phone=" + PHONE).getBody();

        assertThat(page.get("orders")).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"collectionDate,tomorrow", "status,LOST", "phone,12345", "size,0", "size,101", "cursor,0", "cursor,x"})
    void invalidSearchParameterIsNamedInTheError(String parameter, String value) {
        var response = get(ordersPath(temple) + "?" + parameter + "=" + value);

        assertStatus(response, HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().get("fieldErrors").get(0).get("field").asText()).isEqualTo(parameter);
    }

    @Test
    void unknownTempleIsNotFound() {
        assertError(get(ordersPath(999_999)), HttpStatus.NOT_FOUND, "NOT_FOUND");
    }

    @ParameterizedTest
    @CsvSource({
            "'', ",
            "?status=PLACED, PLACED",
            "?phone=9000000007, 9000000007",
            "?collectionDate=2027-02-01, 2027-02-01",
            "?collectionDate=2027-02-01&status=PLACED, 2027-02-01 PLACED"})
    void commonSearchesReadOnlyAFewRowsOfALargeTable(String query, String filterValues) {
        insertManyOrders(20_000);

        assertThat(rowsReadBy(query, filterValues)).isLessThanOrEqualTo(25);
    }

    @Test
    void searchingADateForARareStatusReadsNoMoreThanThatDaysOrders() {
        insertManyOrders(20_000);
        int ordersThatDay = jdbc.queryForObject(
                "SELECT COUNT(*) FROM orders WHERE temple_id = ? AND collection_date = DATE '2027-02-01'",
                Integer.class, temple);

        assertThat(ordersThatDay).isEqualTo(200);
        assertThat(rowsReadBy("?collectionDate=2027-02-01&status=CANCELLED", "2027-02-01 CANCELLED"))
                .isLessThanOrEqualTo(ordersThatDay + 1);
    }

    private int rowsReadBy(String query, String filterValues) {
        lastOrderQuery.set(null);
        search(query);

        List<Object> parameters = new ArrayList<>(List.of(temple));
        if (filterValues != null) {
            parameters.addAll(List.of(filterValues.split(" ")));
        }
        parameters.addAll(List.of(Long.MAX_VALUE, 21));
        String plan = jdbc.queryForObject("EXPLAIN ANALYZE " + lastOrderQuery.get(), String.class, parameters.toArray());

        Matcher scanned = SCAN_COUNT.matcher(plan);
        assertThat(scanned.find()).as(plan).isTrue();
        return Integer.parseInt(scanned.group(1));
    }

    private void insertManyOrders(int count) {
        jdbc.update("""
                INSERT INTO orders (temple_id, devotee_name, phone, counter, collection_date, status, total_amount, placed_at)
                SELECT ?, 'Meera', CAST(9000000000 + MOD(x, 2000) AS VARCHAR), 'Pamba',
                       DATEADD('DAY', MOD(x, 100), DATE '2027-01-10'),
                       CASE WHEN MOD(x, 50) = 0 THEN 'CANCELLED' ELSE 'PLACED' END, 100, CURRENT_TIMESTAMP
                FROM SYSTEM_RANGE(1, ?) AS numbers(x)
                """, temple, count);
    }

    private long place(String phone, LocalDate collectionDate) {
        Map<String, Object> body = orderBody(collectionDate, aravana, 1);
        body.put("phone", phone);
        return createdId(post(ordersPath(temple), body));
    }

    private JsonNode search(String query) {
        var response = get(ordersPath(temple) + query);
        assertStatus(response, HttpStatus.OK);
        return response.getBody();
    }

    private static List<Long> ids(JsonNode page) {
        List<Long> ids = new ArrayList<>();
        page.get("orders").forEach(order -> ids.add(order.get("id").asLong()));
        return ids;
    }
}
