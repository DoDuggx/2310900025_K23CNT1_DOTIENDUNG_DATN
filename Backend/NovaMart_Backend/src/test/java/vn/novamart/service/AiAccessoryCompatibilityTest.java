package vn.novamart.service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.novamart.dto.AiChatDtos.Accessory;
import vn.novamart.dto.AiChatDtos.SpecEvidence;
import vn.novamart.repository.ProductCompatibilityRepository;
import vn.novamart.repository.ProductCompatibilityRepository.Relation;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

class AiAccessoryCompatibilityTest {
    private final ProductCompatibilityRepository repository = mock(ProductCompatibilityRepository.class);
    private final AiCatalogSearch catalog = mock(AiCatalogSearch.class);
    private final AiAccessoryCompatibility compatibility = new AiAccessoryCompatibility(repository, catalog);
    private final List<SpecEvidence> evidence = List.of(new SpecEvidence("Fixture", "fixture", "https://example.invalid/spec", "2026-12-05"));

    @Test
    @DisplayName("ACC-01 Có căn cứ và còn hàng")
    void returnsVerifiedActiveOption() {
        fixture("compatible", List.of(), 5, true);
        assertThat(compatibility.options("1", null, Set.of("mouse"), null, 8).eligible()).hasSize(1);
    }

    @Test
    @DisplayName("ACC-02 Điều kiện được trả rõ, thiếu điều kiện thì loại")
    void requiresConditionsForConditionalSupport() {
        fixture("conditional", List.of("Dùng cáp HDMI 4K 60 Hz."), 5, true);
        var option = compatibility.options("1", "8", Set.of(), null, 8).eligible().getFirst();
        assertThat(option.relation().result().conditions()).containsExactly("Dùng cáp HDMI 4K 60 Hz.");
        fixture("conditional", List.of(), 5, true);
        assertThat(compatibility.options("1", null, Set.of(), null, 8).eligible()).isEmpty();
    }

    @Test
    @DisplayName("ACC-03 Không tương thích có chứng cứ và không được gợi ý")
    void excludesIncompatible() {
        fixture("incompatible", List.of(), 5, true);
        var result = compatibility.options("1", "8", Set.of(), null, 8);
        assertThat(result.eligible()).isEmpty();
        assertThat(result.check().compatibilityStatus()).isEqualTo("incompatible");
    }

    @Test
    @DisplayName("ACC-04 Thiếu quan hệ được báo unknown")
    void reportsUnknownWithoutRelationship() {
        fixture("compatible", List.of(), 5, true);
        when(repository.forDevice(1)).thenReturn(List.of());
        var result = compatibility.options("1", "8", Set.of(), null, 8);
        assertThat(result.eligible()).isEmpty();
        assertThat(result.check().compatibilityStatus()).isEqualTo("unknown");
    }

    @Test
    @DisplayName("ACC-05 Phụ kiện hết hàng không được gợi ý")
    void excludesSoldOut() {
        fixture("compatible", List.of(), 0, true);
        assertThat(compatibility.options("1", null, Set.of(), null, 8).eligible()).isEmpty();
    }

    @Test
    @DisplayName("ACC-06 Phụ kiện ngừng bán bị loại khi đọc lại dữ liệu")
    void excludesDeactivated() {
        fixture("compatible", List.of(), 5, false);
        assertThat(compatibility.options("1", null, Set.of(), null, 8).eligible()).isEmpty();
    }

    @Test
    @DisplayName("ACC-07 Phụ kiện vượt ngân sách bị loại")
    void excludesOverBudget() {
        fixture("compatible", List.of(), 5, true);
        assertThat(compatibility.options("1", null, Set.of(), 2_000_000L, 8).eligible()).isEmpty();
    }

    private void fixture(String status, List<String> conditions, int stock, boolean accessible) {
        var device = AiProductAdviceServiceTest.product("1", "MacBook", "laptop", 50_000_000, 5, Map.of());
        var mouse = AiProductAdviceServiceTest.product("8", "Logitech", "mouse", 2_490_000, stock, Map.of());
        var relation = new Relation("mouse", new Accessory("1", "8", status, "Lý do", conditions, evidence));
        when(repository.forDevice(1)).thenReturn(List.of(relation));
        when(catalog.current(anyList())).thenReturn(accessible ? Map.of("1", device, "8", mouse) : Map.of("1", device));
    }
}
