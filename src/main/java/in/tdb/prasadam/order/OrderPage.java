package in.tdb.prasadam.order;

import java.util.List;

public record OrderPage(List<OrderResponse> orders, Long nextCursor) {
}
