package in.tdb.prasadam.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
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

    @GetMapping("/api/temples/{templeId}/orders")
    public OrderPage search(
            @PathVariable long templeId,
            @RequestParam(required = false) LocalDate collectionDate,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false)
            @Pattern(regexp = CreateOrderRequest.PHONE, message = CreateOrderRequest.PHONE_MESSAGE) String phone,
            @RequestParam(required = false) @Min(1) Long cursor,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return orders.search(new OrderSearch(templeId, collectionDate, status, phone, cursor), size);
    }

    @GetMapping("/api/orders/{orderId}")
    public OrderResponse get(@PathVariable long orderId) {
        return orders.get(orderId);
    }

    @PostMapping("/api/orders/{orderId}/cancel")
    public OrderResponse cancel(@PathVariable long orderId) {
        return orders.cancel(orderId);
    }
}
