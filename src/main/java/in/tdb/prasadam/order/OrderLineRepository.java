package in.tdb.prasadam.order;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OrderLineRepository extends JpaRepository<OrderLine, Long> {

    record ItemQuantity(Long itemId, Long quantity) {
    }

    record DayQuantity(LocalDate collectionDate, Long quantity) {
    }

    @Query("""
            SELECT new in.tdb.prasadam.order.OrderLineRepository$ItemQuantity(l.item.id, SUM(l.quantity))
            FROM OrderLine l JOIN l.order o
            WHERE o.templeId = :templeId AND o.collectionDate = :collectionDate AND o.status = :status
              AND l.item.id IN :itemIds
            GROUP BY l.item.id
            """)
    List<ItemQuantity> quantitiesByItem(long templeId, LocalDate collectionDate, OrderStatus status,
                                        Collection<Long> itemIds);

    @Query("""
            SELECT new in.tdb.prasadam.order.OrderLineRepository$DayQuantity(o.collectionDate, SUM(l.quantity))
            FROM OrderLine l JOIN l.order o
            WHERE l.item.id = :itemId AND o.collectionDate >= :fromDate AND o.status = :status
            GROUP BY o.collectionDate
            ORDER BY SUM(l.quantity) DESC
            LIMIT 1
            """)
    Optional<DayQuantity> busiestDay(long itemId, LocalDate fromDate, OrderStatus status);
}
