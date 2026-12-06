package vn.novamart.dto;

import java.util.List;
import java.util.Map;
import jakarta.validation.constraints.*;

public record ProductWriteRequest(
        @NotBlank @Size(max = 160) @Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*") String slug,
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 64) String categoryId,
        @NotNull @PositiveOrZero @Max(9007199254740991L) Long price,
        @NotNull @PositiveOrZero Integer stockQty,
        @NotBlank @Size(max = 100) String brand,
        @NotBlank @Size(max = 64) String sku,
        @Size(max = 2048) String image,
        @Size(max = 20) List<@NotBlank @Size(max = 2048) String> gallery,
        @Size(max = 12000) String description,
        @Size(max = 50) Map<@NotBlank @Size(max = 100) String, Object> specs,
        @PositiveOrZero @Max(9007199254740991L) Long oldPrice,
        @Size(max = 80) String badge,
        @NotNull Boolean active
) {}
