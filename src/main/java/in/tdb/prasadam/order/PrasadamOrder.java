package in.tdb.prasadam.order;

import in.tdb.prasadam.item.Item;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "orders")
public class PrasadamOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long templeId;

    private String devoteeName;

    private String phone;

    private String counter;

    private LocalDate collectionDate;

    @JdbcTypeCode(SqlTypes.VARCHAR)
    private OrderStatus status;

    private BigDecimal totalAmount;

    private Instant placedAt;

    private Instant cancelledAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.PERSIST)
    @OrderBy("id")
    private List<OrderLine> lines = new ArrayList<>();

    protected PrasadamOrder() {
    }

    PrasadamOrder(long templeId, CreateOrderRequest request, Instant placedAt) {
        this.templeId = templeId;
        this.devoteeName = request.devoteeName().strip();
        this.phone = request.phone();
        this.counter = request.counter().strip();
        this.collectionDate = request.collectionDate();
        this.status = OrderStatus.PLACED;
        this.totalAmount = BigDecimal.ZERO;
        this.placedAt = placedAt;
    }

    void addLine(Item item, int quantity) {
        OrderLine line = new OrderLine(this, item, quantity);
        lines.add(line);
        totalAmount = totalAmount.add(line.getLineTotal());
    }

    public Long getId() {
        return id;
    }

    public Long getTempleId() {
        return templeId;
    }

    public String getDevoteeName() {
        return devoteeName;
    }

    public String getPhone() {
        return phone;
    }

    public String getCounter() {
        return counter;
    }

    public LocalDate getCollectionDate() {
        return collectionDate;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public Instant getPlacedAt() {
        return placedAt;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }

    public List<OrderLine> getLines() {
        return lines;
    }
}
