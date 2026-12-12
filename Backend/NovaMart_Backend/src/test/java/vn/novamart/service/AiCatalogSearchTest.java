package vn.novamart.service;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;
import vn.novamart.dto.ProductResponse;
import vn.novamart.entity.Category;
import vn.novamart.entity.Product;
import vn.novamart.repository.ProductRepository;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AiCatalogSearchTest {
    private final ProductRepository repository = mock(ProductRepository.class);
    private final AiCatalogSearch search = new AiCatalogSearch(repository);

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setup() {
        var catalog = List.of(
                product(1, "laptop", "MacBook Pro 14 M4 Pro", "APL-MBP14-M4P", "Apple", 49_990_000, 12, true),
                product(2, "laptop", "Nova Laptop A12", "NOVA-A12", "Nova", 20_000_000, 7, true),
                product(3, "laptop", "Nova Laptop X10", "NOVA-X10", "Nova", 18_000_000, 2, true),
                product(4, "laptop", "Nova Laptop X13", "NOVA-X13", "Nova", 17_000_000, 9, false),
                product(5, "laptop", "Nova Laptop X14", "NOVA-X14", "Nova", 16_000_000, 0, true));
        when(repository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(new PageImpl<>(catalog));
    }

    @Test
    void recommendsOnlyActiveInStockWithinBudget() {
        var result = search.find("Tư vấn laptop lập trình dưới 20 triệu đồng", List.of(), List.of(), 8);
        assertThat(result.products()).extracting(ProductResponse::id).containsExactly("3");
        assertThat(result.budget()).isEqualTo(19_999_999L);
    }

    @Test
    void recognizesGroupedAndDecimalVietnameseBudgets() {
        assertThat(AiCatalogSearch.budget("toi da 20.000.000 dong")).isEqualTo(20_000_000L);
        assertThat(AiCatalogSearch.budget("duoi 20,5 trieu")).isEqualTo(20_499_999L);
        assertThat(AiCatalogSearch.budget("tam 40 cu")).isEqualTo(40_000_000L);
        assertThat(AiCatalogSearch.budget("toi da 40tr")).isEqualTo(40_000_000L);
        assertThat(AiCatalogSearch.approximate("khoang 40 cu")).isTrue();
        assertThat(AiCatalogSearch.approximate("toi da 40 cu")).isFalse();
        assertThat(AiCatalogSearch.budget("macbook pro 14 m4 pro")).isNull();
    }

    @Test
    @SuppressWarnings("unchecked")
    void recommendationsStayInTheRequestedGroupAndInStock() {
        var phone = product(21, "phone", "Điện thoại A21", "TEL-A21", "Acme", 18_000_000, 9, true);
        var mouse = product(22, "mouse", "Chuột M22", "ACC-M22", "Acme", 2_000_000, 1, true);
        var keyboard = product(23, "accessory", "Bàn phím K23", "ACC-K23", "Acme", 2_000_000, 1, true);
        var laptop = product(24, "laptop", "Laptop A24", "LAP-A24", "Acme", 39_000_000, 1, true);
        when(repository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(phone, mouse, keyboard, laptop)));
        assertThat(search.find("Mua điện thoại cho mẹ, ưu tiên chụp ảnh", List.of(), List.of(), 8)
                .products()).extracting(ProductResponse::id).containsExactly("21");
        assertThat(search.find("Có chuột máy tính tầm 3 củ không?", List.of(), List.of(), 8)
                .products()).extracting(ProductResponse::id).containsExactly("22");
        assertThat(search.find("Mới vào đại học ngành CNTT tầm 40 củ", List.of(), List.of(), 8)
                .products()).extracting(ProductResponse::id).containsExactly("24");
        assertThat(search.find("Laptop 10tr", List.of(), List.of(), 8).products()).isEmpty();
        assertThat(search.find("Laptop gaming tầm 50 củ", List.of(), List.of(), 8).products()).isEmpty();
    }

    @Test
    void identifiesNamedOutOfStockSkuButExcludesDeactivatedSku() {
        var out = search.find("NOVA-X14 còn hàng không?", List.of(), List.of(), 8);
        assertThat(out.explicitlyNamedIds()).containsExactly("5");
        assertThat(out.products()).extracting(ProductResponse::stockQty).containsExactly(0);
        assertThat(search.find("NOVA-X13", List.of(), List.of(), 8).products()).isEmpty();
    }

    @Test
    void locatesByNameSkuBrandAndCategory() {
        assertThat(search.find("MacBook Pro 14 M4 Pro", List.of(), List.of(), 8).products())
                .extracting(ProductResponse::id).containsExactly("1");
        assertThat(search.find("APL-MBP14-M4P", List.of(), List.of(), 8).products())
                .extracting(ProductResponse::id).containsExactly("1");
        assertThat(search.find("Tư vấn laptop Apple", List.of(), List.of(), 8).products())
                .extracting(ProductResponse::id).containsExactly("1");
    }

    @Test
    void excludesWrongModelEvenWhenBrandAndFamilyMatch() {
        assertThat(search.find("Nova Laptop X99 có hàng không?", List.of(), List.of(), 8).products()).isEmpty();
    }

    @Test
    @SuppressWarnings("unchecked")
    void resolvesExactSkuWhenVariantSharesTheBaseSku() {
        var base = product(2, "gaming", "ASUS ROG Zephyrus G16", "ASU-ROG-G16", "ASUS", 64_990_000, 7, true);
        var variant = product(14, "gaming", "ASUS ROG Zephyrus G16 1TB", "ASU-ROG-G16-1TB", "ASUS", 62_990_000, 8, true);
        when(repository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(base, variant)));
        assertThat(search.resolveReference("ASU-ROG-G16-1TB.", item -> true))
                .extracting(ProductResponse::id).containsExactly("14");
        assertThat(search.resolveReference("ASU-ROG-G16", item -> true))
                .extracting(ProductResponse::id).containsExactly("2");
    }

    @Test
    void reloadsOnlyActiveContextIdsAndUsesThemForFollowUp() {
        var rows = List.of(
                product(3, "laptop", "Nova Laptop X10", "NOVA-X10", "Nova", 18_000_000, 2, true),
                product(4, "laptop", "Nova Laptop X13", "NOVA-X13", "Nova", 17_000_000, 9, false));
        when(repository.findAllById(List.of(3L, 4L, 99L))).thenReturn(rows);
        assertThat(search.find("Mẫu đó giá bao nhiêu?", List.of(), List.of(3L, 4L, 99L), 8).products())
                .extracting(ProductResponse::id).containsExactly("3");
    }

    private static Product product(long id, String categoryId, String name, String sku, String brand,
                                   long price, int stock, boolean active) {
        var category = mock(Category.class);
        when(category.getId()).thenReturn(categoryId);
        var product = Product.newProduct();
        ReflectionTestUtils.setField(product, "id", id);
        product.updateCatalog(category, sku.toLowerCase(), name, sku, brand, price, null, stock, null, null,
                List.of(), Map.of(), null, active);
        return product;
    }
}
