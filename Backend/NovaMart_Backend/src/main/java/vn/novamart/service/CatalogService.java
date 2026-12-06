package vn.novamart.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.novamart.dto.CategoryResponse;
import vn.novamart.dto.ProductFilter;
import vn.novamart.dto.ProductPageResponse;
import vn.novamart.dto.ProductResponse;
import vn.novamart.entity.Product;
import vn.novamart.exception.ApiException;
import vn.novamart.repository.CategoryRepository;
import vn.novamart.repository.ProductRepository;

@Service
@Transactional(readOnly = true)
public class CatalogService {
    private static final Set<String> SORT_FIELDS = Set.of("price", "createdAt", "rating", "id");
    private final CategoryRepository categories;
    private final ProductRepository products;

    public CatalogService(CategoryRepository categories, ProductRepository products) {
        this.categories = categories;
        this.products = products;
    }

    public List<CategoryResponse> categories() {
        return categories.findCatalogCategories();
    }

    public ProductPageResponse products(ProductFilter filter, String[] sorts) {
        if (filter.minPrice() != null && filter.maxPrice() != null && filter.minPrice() > filter.maxPrice()) {
            throw ApiException.invalid("minPrice", "Giá tối thiểu phải nhỏ hơn hoặc bằng giá tối đa.");
        }

        var pageable = PageRequest.of(filter.page(), filter.size(), parseSort(sorts));
        var specification = matchingProducts(filter);
        if (pageable.getOffset() > Integer.MAX_VALUE) {
            long total = products.count(specification);
            int pages = (int) Math.min(Integer.MAX_VALUE, Math.ceilDiv(total, filter.size()));
            return new ProductPageResponse(List.of(), total, pages, filter.page(), filter.size());
        }

        var result = products.findAll(specification, pageable);
        return new ProductPageResponse(result.getContent().stream().map(ProductResponse::from).toList(),
                result.getTotalElements(), result.getTotalPages(), result.getNumber(), result.getSize());
    }

    public ProductResponse productById(long id) {
        return products.findByIdAndActiveTrue(id).map(ProductResponse::from)
                .orElseThrow(ApiException::productNotFound);
    }

    public ProductResponse productBySlug(String slug) {
        return products.findBySlugAndActiveTrue(slug).map(ProductResponse::from)
                .orElseThrow(ApiException::productNotFound);
    }

    private Specification<Product> matchingProducts(ProductFilter filter) {
        return (root, query, builder) -> {
            var conditions = new ArrayList<Predicate>();
            conditions.add(builder.isTrue(root.get("active")));
            if (filter.keyword() != null && !filter.keyword().isBlank()) {
                String keyword = filter.keyword().strip().toLowerCase(Locale.ROOT)
                        .replace("!", "!!").replace("%", "!%").replace("_", "!_");
                String pattern = "%" + keyword + "%";
                conditions.add(builder.or(
                        builder.like(builder.lower(root.get("name")), pattern, '!'),
                        builder.like(builder.lower(root.get("brand")), pattern, '!'),
                        builder.like(builder.lower(root.get("sku")), pattern, '!')));
            }
            if (filter.categoryId() != null && !filter.categoryId().isBlank()) {
                conditions.add(builder.equal(root.get("category").get("id"), filter.categoryId().strip()));
            }
            if (filter.brand() != null && !filter.brand().isBlank()) {
                conditions.add(builder.equal(builder.lower(root.get("brand")),
                        filter.brand().strip().toLowerCase(Locale.ROOT)));
            }
            if (filter.minPrice() != null) {
                conditions.add(builder.ge(root.get("price"), filter.minPrice()));
            }
            if (filter.maxPrice() != null) {
                conditions.add(builder.le(root.get("price"), filter.maxPrice()));
            }
            return builder.and(conditions.toArray(Predicate[]::new));
        };
    }

    private Sort parseSort(String[] values) {
        var orders = new ArrayList<Sort.Order>();
        if (values != null) {
            for (String value : values) {
                String[] parts = value.split(",", -1);
                if (parts.length != 2 || !SORT_FIELDS.contains(parts[0])
                        || !(parts[1].equals("asc") || parts[1].equals("desc"))) {
                    throw ApiException.invalid("sort", "Tham số sort phải có dạng trường,asc hoặc trường,desc.");
                }
                orders.add(new Sort.Order(Sort.Direction.fromString(parts[1]), parts[0]));
            }
        }
        if (orders.stream().noneMatch(order -> order.getProperty().equals("id"))) {
            orders.add(Sort.Order.asc("id"));
        }
        return Sort.by(orders);
    }
}
