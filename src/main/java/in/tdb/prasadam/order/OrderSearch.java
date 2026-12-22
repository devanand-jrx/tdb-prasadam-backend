package in.tdb.prasadam.order;

import java.time.LocalDate;
import java.util.Objects;
import java.util.stream.Stream;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

public record OrderSearch(long templeId, LocalDate collectionDate, OrderStatus status, String phone, Long cursor) {

    private static final long BEFORE_NEWEST = Long.MAX_VALUE;

    Specification<PrasadamOrder> toSpecification() {
        return Specification.allOf(
                matches("templeId", templeId),
                matches("collectionDate", collectionDate),
                matches("status", status),
                matches("phone", phone),
                olderThanCursor());
    }

    Sort newestFirstAlongIndex() {
        String[] indexedColumns = Stream.of("templeId", mostSelectiveFilter(), "id")
                .filter(Objects::nonNull)
                .toArray(String[]::new);
        return Sort.by(Sort.Direction.DESC, indexedColumns);
    }

    private String mostSelectiveFilter() {
        if (phone != null) {
            return "phone";
        }
        if (collectionDate != null) {
            return "collectionDate";
        }
        return status != null ? "status" : null;
    }

    private static Specification<PrasadamOrder> matches(String field, Object value) {
        return (order, query, cb) -> value == null ? null : cb.equal(order.get(field), value);
    }

    private Specification<PrasadamOrder> olderThanCursor() {
        return (order, query, cb) -> cb.lessThan(order.get("id"), cursor == null ? BEFORE_NEWEST : cursor);
    }
}
