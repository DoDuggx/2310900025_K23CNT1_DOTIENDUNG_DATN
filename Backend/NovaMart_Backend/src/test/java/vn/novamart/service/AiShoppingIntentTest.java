package vn.novamart.service;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.assertj.core.api.Assertions.assertThat;

class AiShoppingIntentTest {
    private static final List<String> ACCESSORIES = List.of("Gợi ý chuột và bàn phím tương thích với MacBook.");

    @Test
    void newDeviceAndBudgetOverrideAccessoryHistory() {
        assertThat(AiShoppingIntent.of("Mình cần laptop chơi game tầm 50 triệu, tư vấn giúp mình nhé.",
                ACCESSORIES, true).mode()).isEqualTo(AiShoppingIntent.Mode.GENERAL);
    }

    @Test
    void askingForSuitableHardwareIsARecommendation() {
        assertThat(AiShoppingIntent.of("Mình hay chơi Valorant, GTA V và học lập trình, shop có máy nào phù hợp không?",
                ACCESSORIES, true).mode()).isEqualTo(AiShoppingIntent.Mode.GENERAL);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Tầm 42 củ cần máy dựng video", "Giúp tìm máy cho sinh viên học CNTT với 40tr",
            "Đổi qua điện thoại cho ba mẹ, 25 triệu", "Mình muốn chuột máy tính dưới 3 triệu",
            "Ưu tiên máy có màn hình đẹp để làm đồ họa tầm 40 củ"})
    void clearNewShoppingTargetsDoNotUseAccessoryBudget(String message) {
        assertThat(AiShoppingIntent.of(message, ACCESSORIES, true).mode()).isEqualTo(AiShoppingIntent.Mode.GENERAL);
        assertThat(AiCatalogSearch.hasShoppingTarget(AiInputPolicy.normalize(message))).isTrue();
    }

    @Test
    void bareBudgetRetainsCompatibilityButBundleHasItsOwnMode() {
        assertThat(AiShoppingIntent.of("Tối đa 3 củ", ACCESSORIES, true).mode()).isEqualTo(AiShoppingIntent.Mode.ACCESSORIES);
        var bundle = AiShoppingIntent.of("Mình có 60 triệu, muốn mua laptop, chuột và bàn phím.", List.of(), false);
        assertThat(bundle.mode()).isEqualTo(AiShoppingIntent.Mode.BUNDLE);
        assertThat(bundle.accessoryKinds()).containsExactlyInAnyOrder("mouse", "keyboard");
    }

    @Test
    void alternativesAndRankingHaveDifferentIntent() {
        assertThat(AiShoppingIntent.of("Có máy nào rẻ hơn một chút không?", List.of(), false).mode())
                .isEqualTo(AiShoppingIntent.Mode.GENERAL);
        assertThat(AiShoppingIntent.of("Máy nào có RAM cao hơn?", List.of(), false, true).mode())
                .isEqualTo(AiShoppingIntent.Mode.COMPARISON);
        assertThat(AiShoppingIntent.of("Máy nào phù hợp hơn cho lập trình?", List.of(), false, true).mode())
                .isEqualTo(AiShoppingIntent.Mode.COMPARISON);
    }
}
