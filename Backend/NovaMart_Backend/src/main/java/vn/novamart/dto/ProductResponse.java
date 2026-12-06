package vn.novamart.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import vn.novamart.entity.Product;

public record ProductResponse(
        String id, String slug, String name, String categoryId, long price, int stockQty,
        String brand, String sku, String image, List<String> gallery, String description,
        Map<String, Object> specs, Long oldPrice, BigDecimal rating, int reviewCount,
        String badge, Instant createdAt, boolean active
) {
    public static ProductResponse from(Product product) {
        return new ProductResponse(
                product.getId().toString(), product.getSlug(), product.getName(), product.getCategory().getId(),
                product.getPrice(), product.getStockQty(), product.getBrand(), product.getSku(), product.getImage(),
                product.getGallery(), product.getDescription(), product.getSpecs(), product.getOldPrice(),
                product.getRating(), product.getReviewCount(), product.getBadge(), product.getCreatedAt(), product.isActive()
        );
    }
}
