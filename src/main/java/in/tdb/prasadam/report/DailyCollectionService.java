package in.tdb.prasadam.report;

import in.tdb.prasadam.order.OrderStatus;
import in.tdb.prasadam.temple.TempleRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DailyCollectionService {

    private final DailyCollectionRepository collections;
    private final TempleRepository temples;
    private final ZoneId businessZone;

    public DailyCollectionService(DailyCollectionRepository collections, TempleRepository temples,
                                  ZoneId businessZone) {
        this.collections = collections;
        this.temples = temples;
        this.businessZone = businessZone;
    }

    @Transactional(readOnly = true)
    public DailyCollectionReport reportFor(long templeId, LocalDate date) {
        temples.requireExists(templeId);
        Instant dayStart = date.atStartOfDay(businessZone).toInstant();
        Instant nextDayStart = date.plusDays(1).atStartOfDay(businessZone).toInstant();
        List<ItemCollection> items =
                collections.collectedPerItem(templeId, OrderStatus.PLACED, dayStart, nextDayStart);
        return DailyCollectionReport.of(templeId, date, items);
    }
}
