package in.tdb.prasadam.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

public record OrderResponse(long id, long templeId, String devoteeName, String phone, String counter,
                            LocalDate collectionDate, OrderStatus status, List<Line> items,
                            BigDecimal totalAmount, OffsetDateTime placedAt, OffsetDateTime cancelledAt) {

    public record Line(long itemId, String name, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {
    }

    static OrderResponse from(PrasadamOrder order, ZoneId zone) {
        List<Line> lines = order.getLines().stream()
                .map(l -> new Line(l.getItem().getId(), l.getItem().getName(), l.getQuantity(),
                        l.getUnitPrice(), l.getLineTotal()))
                .toList();
        return new OrderResponse(order.getId(), order.getTempleId(), order.getDevoteeName(), order.getPhone(),
                order.getCounter(), order.getCollectionDate(), order.getStatus(), lines, order.getTotalAmount(),
                inZone(order.getPlacedAt(), zone), inZone(order.getCancelledAt(), zone));
    }

    private static OffsetDateTime inZone(Instant instant, ZoneId zone) {
        return instant == null ? null : instant.atZone(zone).toOffsetDateTime();
    }
}
