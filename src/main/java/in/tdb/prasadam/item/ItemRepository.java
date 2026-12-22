package in.tdb.prasadam.item;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ItemRepository extends JpaRepository<Item, Long> {

    List<Item> findByTempleIdOrderByName(long templeId);

    Optional<Item> findByIdAndTempleId(long id, long templeId);

    List<Item> findByTempleIdAndIdIn(long templeId, Collection<Long> ids);
}
