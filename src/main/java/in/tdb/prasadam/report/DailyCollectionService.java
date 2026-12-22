package in.tdb.prasadam.report;

import in.tdb.prasadam.common.ApiException;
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

    private static final int FIRST_YEAR = 2000;
    private static final int LAST_YEAR = 9999;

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
        rejectOutOfRange(date);
        Instant dayStart = date.atStartOfDay(businessZone).toInstant();
        Instant nextDayStart = date.plusDays(1).atStartOfDay(businessZone).toInstant();
        List<ItemCollection> items =
                collections.collectedPerItem(templeId, OrderStatus.PLACED, dayStart, nextDayStart);
        return DailyCollectionReport.of(templeId, date, items);
    }

    private static void rejectOutOfRange(LocalDate date) {
        if (date.getYear() < FIRST_YEAR || date.getYear() > LAST_YEAR) {
            throw ApiException.badRequest("DATE_OUT_OF_RANGE",
                    "Date must be between the years " + FIRST_YEAR + " and " + LAST_YEAR);
        }
    }
}
