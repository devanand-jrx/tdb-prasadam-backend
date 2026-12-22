package in.tdb.prasadam.order;

import in.tdb.prasadam.common.ApiException;
import in.tdb.prasadam.item.Item;
import in.tdb.prasadam.item.ItemRepository;
import in.tdb.prasadam.temple.TempleRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "id");

    private final OrderRepository orders;
    private final ItemRepository items;
    private final TempleRepository temples;
    private final Clock clock;
    private final ZoneId businessZone;

    public OrderService(OrderRepository orders, ItemRepository items, TempleRepository temples, Clock clock,
                        ZoneId businessZone) {
        this.orders = orders;
        this.items = items;
        this.temples = temples;
        this.clock = clock;
        this.businessZone = businessZone;
    }

    @Transactional
    public OrderResponse place(long templeId, CreateOrderRequest request) {
        temples.requireExists(templeId);
        rejectPastCollectionDate(request.collectionDate());
        List<Long> itemIds = distinctItemIds(request);
        Map<Long, Item> itemsById = items.findByTempleIdAndIdIn(templeId, itemIds).stream()
                .collect(Collectors.toMap(Item::getId, Function.identity()));

        PrasadamOrder order = new PrasadamOrder(templeId, request,
                clock.instant().truncatedTo(ChronoUnit.MICROS));
        for (CreateOrderRequest.Line line : request.items()) {
            order.addLine(requireOrderable(itemsById.get(line.itemId()), line.itemId()), line.quantity());
        }
        return OrderResponse.from(orders.save(order), businessZone);
    }

    @Transactional(readOnly = true)
    public OrderResponse get(long orderId) {
        return orders.findWithLinesById(orderId)
                .map(order -> OrderResponse.from(order, businessZone))
                .orElseThrow(() -> ApiException.notFound("Order", orderId));
    }

    @Transactional(readOnly = true)
    public OrderPage search(OrderSearch search, int size) {
        temples.requireExists(search.templeId());
        List<PrasadamOrder> found = orders.findBy(search.toSpecification(),
                query -> query.sortBy(NEWEST_FIRST).limit(size + 1).all());
        boolean hasMore = found.size() > size;
        List<OrderResponse> page = found.stream().limit(size)
                .map(order -> OrderResponse.from(order, businessZone))
                .toList();
        return new OrderPage(page, hasMore ? page.getLast().id() : null);
    }

    private void rejectPastCollectionDate(LocalDate collectionDate) {
        if (collectionDate.isBefore(LocalDate.ofInstant(clock.instant(), businessZone))) {
            throw ApiException.badRequest("COLLECTION_DATE_PAST", "Collection date must be today or later");
        }
    }

    private static List<Long> distinctItemIds(CreateOrderRequest request) {
        List<Long> ids = request.items().stream().map(CreateOrderRequest.Line::itemId).distinct().toList();
        if (ids.size() < request.items().size()) {
            throw ApiException.badRequest("DUPLICATE_ITEM", "Each item may appear only once in an order");
        }
        return ids;
    }

    private static Item requireOrderable(Item item, long requestedId) {
        if (item == null) {
            throw ApiException.unprocessable("ITEM_NOT_AVAILABLE",
                    "Item " + requestedId + " is not sold at this temple");
        }
        if (!item.isActive()) {
            throw ApiException.unprocessable("ITEM_INACTIVE", item.getName() + " is not available for order");
        }
        return item;
    }
}
