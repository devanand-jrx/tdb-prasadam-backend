package in.tdb.prasadam.report;

import in.tdb.prasadam.order.OrderLine;
import in.tdb.prasadam.order.OrderStatus;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface DailyCollectionRepository extends Repository<OrderLine, Long> {

    @Query("""
            SELECT new in.tdb.prasadam.report.ItemCollection(i.id, i.name, SUM(l.quantity), SUM(l.lineTotal))
            FROM OrderLine l JOIN l.order o JOIN l.item i
            WHERE o.templeId = :templeId AND o.status = :status
              AND o.placedAt >= :dayStart AND o.placedAt < :nextDayStart
            GROUP BY i.id, i.name
            ORDER BY i.name
            """)
    List<ItemCollection> collectedPerItem(long templeId, OrderStatus status, Instant dayStart, Instant nextDayStart);
}
