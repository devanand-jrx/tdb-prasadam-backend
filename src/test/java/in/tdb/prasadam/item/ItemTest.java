package in.tdb.prasadam.item;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import in.tdb.prasadam.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;

class ItemTest extends IntegrationTest {

    @Test
    void itemIsCreatedUpdatedAndListedForItsTempleOnly() {
        long temple = newTemple();
        long aravana = newItem(temple, "Aravana", "100");
        newItem(newTemple(), "Appam", "50");

        assertStatus(put(itemsPath(temple) + "/" + aravana, itemBody("Aravana", "110.50", false)), HttpStatus.OK);

        JsonNode listed = get(itemsPath(temple)).getBody();
        assertThat(listed).hasSize(1);
        assertThat(listed.get(0).get("name").asText()).isEqualTo("Aravana");
        assertThat(listed.get(0).get("price").decimalValue()).isEqualByComparingTo("110.50");
        assertThat(listed.get(0).get("active").asBoolean()).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "10.555", "100000"})
    void priceMustBePositiveWithAtMostTwoDecimals(String price) {
        var response = post(itemsPath(newTemple()), itemBody("Aravana", price, true));

        assertError(response, HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
        assertThat(response.getBody().get("fieldErrors").get(0).get("field").asText()).isEqualTo("price");
    }

    @Test
    void sameNameInAnyLetterCaseIsRejectedWithinOneTemple() {
        long temple = newTemple();
        newItem(temple, "Aravana", "100");

        assertError(post(itemsPath(temple), itemBody("Aravana", "90", true)), HttpStatus.CONFLICT, "ITEM_NAME_TAKEN");
        assertError(post(itemsPath(temple), itemBody("aravana", "90", true)), HttpStatus.CONFLICT, "ITEM_NAME_TAKEN");
    }

    @Test
    void unknownTempleAndAnotherTemplesItemAreNotFound() {
        long item = newItem(newTemple(), "Aravana", "100");

        assertError(get(itemsPath(999_999)), HttpStatus.NOT_FOUND, "NOT_FOUND");
        assertError(get(itemsPath(newTemple()) + "/" + item), HttpStatus.NOT_FOUND, "NOT_FOUND");
    }
}
