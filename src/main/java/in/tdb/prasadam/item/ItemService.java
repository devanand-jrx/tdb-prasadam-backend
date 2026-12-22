package in.tdb.prasadam.item;

import in.tdb.prasadam.common.ApiException;
import in.tdb.prasadam.temple.TempleRepository;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ItemService {

    private final ItemRepository items;
    private final TempleRepository temples;

    public ItemService(ItemRepository items, TempleRepository temples) {
        this.items = items;
        this.temples = temples;
    }

    @Transactional
    public ItemResponse create(long templeId, ItemRequest request) {
        temples.requireExists(templeId);
        return save(new Item(templeId), request);
    }

    @Transactional
    public ItemResponse update(long templeId, long itemId, ItemRequest request) {
        return save(find(templeId, itemId), request);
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
                .orElseThrow(() -> ApiException.notFound("Item", itemId));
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
