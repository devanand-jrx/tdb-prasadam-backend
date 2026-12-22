package in.tdb.prasadam.order;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface OrderRepository extends JpaRepository<PrasadamOrder, Long>,
        JpaSpecificationExecutor<PrasadamOrder> {

    @EntityGraph(attributePaths = "lines.item")
    Optional<PrasadamOrder> findWithLinesById(long id);
}
