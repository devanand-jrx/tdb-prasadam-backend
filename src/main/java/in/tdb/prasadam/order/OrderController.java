package in.tdb.prasadam.order;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OrderController {

    private final OrderService orders;

    public OrderController(OrderService orders) {
        this.orders = orders;
    }

    @PostMapping("/api/temples/{templeId}/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse place(@PathVariable long templeId, @Valid @RequestBody CreateOrderRequest request) {
        return orders.place(templeId, request);
    }

    @GetMapping("/api/orders/{orderId}")
    public OrderResponse get(@PathVariable long orderId) {
        return orders.get(orderId);
    }
}
