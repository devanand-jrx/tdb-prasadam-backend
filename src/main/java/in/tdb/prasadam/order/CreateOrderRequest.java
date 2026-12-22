package in.tdb.prasadam.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public record CreateOrderRequest(
        @NotBlank @Size(max = 100) String devoteeName,
        @NotNull @Pattern(regexp = PHONE, message = PHONE_MESSAGE) String phone,
        @NotBlank @Size(max = 50) String counter,
        @NotNull LocalDate collectionDate,
        @NotEmpty @Size(max = 50) @Valid List<@NotNull Line> items) {

    static final String PHONE = "[6-9][0-9]{9}";
    static final String PHONE_MESSAGE = "must be a 10-digit Indian mobile number";

    public record Line(@NotNull Long itemId, @NotNull @Min(1) @Max(1000) Integer quantity) {
    }
}
