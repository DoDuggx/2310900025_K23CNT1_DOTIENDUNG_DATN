package vn.novamart.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record ProductFilter(
        @Size(max = 200) String keyword,
        @Size(max = 64) String categoryId,
        @Size(max = 100) String brand,
        @PositiveOrZero Long minPrice,
        @PositiveOrZero Long maxPrice,
        @Min(0) Integer page,
        @Min(1) @Max(100) Integer size
) {
    public ProductFilter {
        page = page == null ? 0 : page;
        size = size == null ? 8 : size;
    }
}
