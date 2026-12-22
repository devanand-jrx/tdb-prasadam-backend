package in.tdb.prasadam.item;

import in.tdb.prasadam.common.ApiException;
import in.tdb.prasadam.order.OrderLineRepository;
import in.tdb.prasadam.order.OrderStatus;
import in.tdb.prasadam.temple.TempleRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ItemService {

    private final ItemRepository items;
    private final TempleRepository temples;
    private final OrderLineRepository orderLines;
    private final Clock clock;
    private final ZoneId businessZone;

    public ItemService(ItemRepository items, TempleRepository temples, OrderLineRepository orderLines,
                       Clock clock, ZoneId businessZone) {
        this.items = items;
        this.temples = temples;
        this.orderLines = orderLines;
        this.clock = clock;
        this.businessZone = businessZone;
    }

    @Transactional
    public ItemResponse create(long templeId, ItemRequest request) {
        temples.requireExists(templeId);
        return save(new Item(templeId), request);
    }

    @Transactional
    public ItemResponse update(long templeId, long itemId, ItemRequest request) {
        Item item = items.lockAllInIdOrder(templeId, List.of(itemId)).stream().findFirst()
                .orElseThrow(() -> itemNotFound(itemId));
        rejectLimitBelowExistingOrders(itemId, request.dailyLimit());
        return save(item, request);
    }

    @Transactional(readOnly = true)
    public List<ItemResponse> list(long templeId) {
        temples.requireExists(templeId);
        return items.findByTempleIdOrderByName(templeId).stream().map(ItemResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ItemResponse get(long templeId, long itemId) {
        return ItemResponse.from(find(templeId, itemId));
    }

    private Item find(long templeId, long itemId) {
        return items.findByIdAndTempleId(itemId, templeId)
                .orElseThrow(() -> itemNotFound(itemId));
    }

    private static ApiException itemNotFound(long itemId) {
        return ApiException.notFound("Item", itemId);
    }

    private void rejectLimitBelowExistingOrders(long itemId, Integer newLimit) {
        if (newLimit == null) {
            return;
        }
        LocalDate today = LocalDate.ofInstant(clock.instant(), businessZone);
        orderLines.busiestDay(itemId, today, OrderStatus.PLACED)
                .filter(day -> day.quantity() > newLimit)
                .ifPresent(day -> {
                    throw ApiException.conflict("DAILY_LIMIT_BELOW_ORDERS",
                            day.quantity() + " are already ordered for " + day.collectionDate());
                });
    }

    private ItemResponse save(Item item, ItemRequest request) {
        item.update(request.name(), request.price(), request.active(), request.dailyLimit());
        try {
            return ItemResponse.from(items.saveAndFlush(item));
        } catch (DataIntegrityViolationException ex) {
            throw ApiException.conflict("ITEM_NAME_TAKEN",
                    "This temple already has an item named " + item.getName());
        }
    }
}
