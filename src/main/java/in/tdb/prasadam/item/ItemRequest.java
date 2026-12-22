package in.tdb.prasadam.item;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ItemRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull @DecimalMin("0.01")
        @Digits(integer = 5, fraction = 2, message = "must be at most 99999.99 with no more than 2 decimals")
        BigDecimal price,
        @NotNull Boolean active,
        @Min(1) @Max(1_000_000) Integer dailyLimit) {
}
