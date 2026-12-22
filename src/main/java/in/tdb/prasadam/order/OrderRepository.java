package in.tdb.prasadam.order;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface OrderRepository extends JpaRepository<PrasadamOrder, Long>,
        JpaSpecificationExecutor<PrasadamOrder> {

    @EntityGraph(attributePaths = "lines.item")
    Optional<PrasadamOrder> findWithLinesById(long id);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE PrasadamOrder o SET o.status = :cancelled, o.cancelledAt = :cancelledAt
            WHERE o.id = :id AND o.status = :placed
            """)
    int cancelIfPlaced(long id, OrderStatus placed, OrderStatus cancelled, Instant cancelledAt);
}
