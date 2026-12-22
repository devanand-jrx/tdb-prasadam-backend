package in.tdb.prasadam.item;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "items")
public class Item {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long templeId;

    private String name;

    private BigDecimal price;

    private boolean active;

    private Integer dailyLimit;

    protected Item() {
    }

    public Item(long templeId) {
        this.templeId = templeId;
    }

    public void update(String name, BigDecimal price, boolean active, Integer dailyLimit) {
        this.name = name.strip();
        this.price = price.setScale(2);
        this.active = active;
        this.dailyLimit = dailyLimit;
    }

    public Long getId() {
        return id;
    }

    public Long getTempleId() {
        return templeId;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public boolean isActive() {
        return active;
    }

    public Integer getDailyLimit() {
        return dailyLimit;
    }
}
