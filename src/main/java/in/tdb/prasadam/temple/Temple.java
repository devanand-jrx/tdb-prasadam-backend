package in.tdb.prasadam.temple;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "temples")
public class Temple {

    @Id
    private Long id;

    private String name;

    protected Temple() {
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
