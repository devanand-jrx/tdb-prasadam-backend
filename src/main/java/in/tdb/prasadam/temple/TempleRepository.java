package in.tdb.prasadam.temple;

import in.tdb.prasadam.common.ApiException;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TempleRepository extends JpaRepository<Temple, Long> {

    default void requireExists(long templeId) {
        if (!existsById(templeId)) {
            throw ApiException.notFound("Temple", templeId);
        }
    }
}
