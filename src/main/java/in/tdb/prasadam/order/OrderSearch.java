package in.tdb.prasadam.order;

import java.time.LocalDate;
import java.util.stream.Stream;
import org.springframework.data.jpa.domain.Specification;

public record OrderSearch(long templeId, LocalDate collectionDate, OrderStatus status, String phone, Long cursor) {

    Specification<PrasadamOrder> toSpecification() {
        return Specification.allOf(Stream.of(
                        matches("templeId", templeId),
                        matches("collectionDate", collectionDate),
                        matches("status", status),
                        matches("phone", phone),
                        placedBeforeCursor())
                .toList());
    }

    private static Specification<PrasadamOrder> matches(String field, Object value) {
        return (order, query, cb) -> value == null ? null : cb.equal(order.get(field), value);
    }

    private Specification<PrasadamOrder> placedBeforeCursor() {
        return (order, query, cb) -> cursor == null ? null : cb.lessThan(order.get("id"), cursor);
    }
}
