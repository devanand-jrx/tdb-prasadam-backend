package in.tdb.prasadam.item;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/temples/{templeId}/items")
public class ItemController {

    private final ItemService items;

    public ItemController(ItemService items) {
        this.items = items;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ItemResponse create(@PathVariable long templeId, @Valid @RequestBody ItemRequest request) {
        return items.create(templeId, request);
    }

    @PutMapping("/{itemId}")
    public ItemResponse update(@PathVariable long templeId, @PathVariable long itemId,
                               @Valid @RequestBody ItemRequest request) {
        return items.update(templeId, itemId, request);
    }

    @GetMapping
    public List<ItemResponse> list(@PathVariable long templeId) {
        return items.list(templeId);
    }

    @GetMapping("/{itemId}")
    public ItemResponse get(@PathVariable long templeId, @PathVariable long itemId) {
        return items.get(templeId, itemId);
    }
}
