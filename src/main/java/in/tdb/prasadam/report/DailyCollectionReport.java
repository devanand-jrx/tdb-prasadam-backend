package in.tdb.prasadam.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DailyCollectionReport(long templeId, LocalDate date, List<ItemCollection> items,
                                    BigDecimal totalAmount) {

    static DailyCollectionReport of(long templeId, LocalDate date, List<ItemCollection> items) {
        BigDecimal total = items.stream().map(ItemCollection::amount).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        return new DailyCollectionReport(templeId, date, items, total);
    }
}
