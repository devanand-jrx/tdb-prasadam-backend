package in.tdb.prasadam.report;

import java.math.BigDecimal;

public record ItemCollection(Long itemId, String name, Long quantity, BigDecimal amount) {
}
