package in.tdb.prasadam.item;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ItemRepository extends JpaRepository<Item, Long> {

    List<Item> findByTempleIdOrderByName(long templeId);

    Optional<Item> findByIdAndTempleId(long id, long templeId);

    List<Item> findByTempleIdAndIdIn(long templeId, Collection<Long> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Item i WHERE i.templeId = :templeId AND i.id IN :ids ORDER BY i.id")
    List<Item> lockAllInIdOrder(long templeId, Collection<Long> ids);
}
