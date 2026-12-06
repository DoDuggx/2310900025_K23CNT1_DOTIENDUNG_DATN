package vn.novamart.dto;

import java.util.List;

public record ProductPageResponse(
        List<ProductResponse> content, long totalElements, int totalPages, int number, int size
) {}
