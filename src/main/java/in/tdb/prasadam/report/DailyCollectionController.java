package in.tdb.prasadam.report;

import java.time.LocalDate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DailyCollectionController {

    private final DailyCollectionService collections;

    public DailyCollectionController(DailyCollectionService collections) {
        this.collections = collections;
    }

    @GetMapping("/api/temples/{templeId}/daily-collection")
    public DailyCollectionReport dailyCollection(@PathVariable long templeId, @RequestParam LocalDate date) {
        return collections.reportFor(templeId, date);
    }
}
