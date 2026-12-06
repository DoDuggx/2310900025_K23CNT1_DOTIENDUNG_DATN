package vn.novamart.service;

import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.novamart.dto.ProductResponse;
import vn.novamart.dto.ProductWriteRequest;
import vn.novamart.entity.Product;
import vn.novamart.exception.ApiException;
import vn.novamart.repository.CategoryRepository;
import vn.novamart.repository.ProductRepository;

@Service
@Transactional
public class AdminProductService {
    private final ProductRepository products;
    private final CategoryRepository categories;

    public AdminProductService(ProductRepository products, CategoryRepository categories) {
        this.products = products;
        this.categories = categories;
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> list() {
        return products.findAll(Sort.by(Sort.Direction.DESC, "id")).stream().map(ProductResponse::from).toList();
    }

    public ProductResponse create(ProductWriteRequest input) {
        return save(Product.newProduct(), input);
    }

    public ProductResponse update(long id, ProductWriteRequest input) {
        return save(find(id), input);
    }

    public void deactivate(long id) {
        find(id).deactivate();
    }

    private Product find(long id) {
        return products.findForUpdate(id).orElseThrow(ApiException::productNotFound);
    }

    private ProductResponse save(Product product, ProductWriteRequest input) {
        var category = categories.findById(input.categoryId())
                .orElseThrow(() -> ApiException.invalid("categoryId", "Danh mục không tồn tại."));
        String sku = input.sku().strip().toUpperCase(Locale.ROOT);
        if (products.findBySku(sku).filter(other -> !other.getId().equals(product.getId())).isPresent()) {
            throw duplicateSku();
        }
        if (products.findBySlug(input.slug()).filter(other -> !other.getId().equals(product.getId())).isPresent()) {
            throw duplicateSlug();
        }
        if (input.oldPrice() != null && input.oldPrice() <= input.price()) {
            throw ApiException.invalid("oldPrice", "Giá cũ phải lớn hơn giá bán.");
        }

        var specs = input.specs() == null ? Map.<String, Object>of() : input.specs();
        for (Object value : specs.values()) {
            if (!(value instanceof Number) && !(value instanceof String text && text.length() <= 500)) {
                throw ApiException.invalid("specs", "Giá trị thông số phải là số hoặc văn bản tối đa 500 ký tự.");
            }
        }
        var gallery = input.gallery() == null ? List.<String>of() : input.gallery().stream()
                .map(url -> imageUrl(url, "gallery")).toList();
        product.updateCatalog(category, input.slug(), input.name().strip(), sku, input.brand().strip(),
                input.price(), input.oldPrice(), input.stockQty(), input.description(),
                imageUrl(input.image(), "image"), gallery, specs, input.badge(), input.active());
        try {
            return ProductResponse.from(products.saveAndFlush(product));
        } catch (DataIntegrityViolationException ex) {
            if (ApiException.hasConstraint(ex, "uq_products_sku")) throw duplicateSku();
            if (ApiException.hasConstraint(ex, "uq_products_slug")) throw duplicateSlug();
            throw ex;
        }
    }

    private static String imageUrl(String value, String field) {
        if (value == null || value.isBlank()) return null;
        try {
            URI uri = URI.create(value.strip());
            if (uri.getHost() != null && uri.getUserInfo() == null &&
                    ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))) {
                return uri.toString();
            }
        } catch (IllegalArgumentException ignored) {
            // Return a field-specific validation error for a malformed URL.
        }
        throw ApiException.invalid(field, "Ảnh phải dùng URL HTTP hoặc HTTPS hợp lệ.");
    }

    private static ApiException duplicateSku() {
        return ApiException.conflict("sku", "SKU này đã được sử dụng.");
    }

    private static ApiException duplicateSlug() {
        return ApiException.conflict("slug", "Slug này đã được sử dụng.");
    }
}
