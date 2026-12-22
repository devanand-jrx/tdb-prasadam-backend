package in.tdb.prasadam.item;

import java.math.BigDecimal;

public record ItemResponse(long id, long templeId, String name, BigDecimal price, boolean active,
                           Integer dailyLimit) {

    static ItemResponse from(Item item) {
        return new ItemResponse(item.getId(), item.getTempleId(), item.getName(), item.getPrice(), item.isActive(),
                item.getDailyLimit());
    }
}
