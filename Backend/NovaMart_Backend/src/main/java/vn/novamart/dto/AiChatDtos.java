package vn.novamart.dto;

import java.util.List;
import java.util.Map;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AiChatDtos {
    public static final int MESSAGE_LIMIT = 2000;

    private AiChatDtos() {}

    public record ChatRequest(@NotBlank @Size(max = MESSAGE_LIMIT) String message,
                              @Valid ChatContext context) {}

    public record ChatContext(@Size(max = 3) List<@NotBlank @Size(max = MESSAGE_LIMIT) String> recentUserMessages,
                              @Size(max = 5) List<@NotBlank @Pattern(regexp = "[1-9][0-9]{0,18}") String> productIds,
                              @Size(max = 4) List<@NotBlank @Pattern(regexp = "[1-9][0-9]{0,18}") String> comparisonProductIds,
                              @Size(max = 4) List<@NotBlank @Pattern(regexp = "[1-9][0-9]{0,18}") String> accessoryProductIds,
                              @Pattern(regexp = "[1-9][0-9]{0,18}") String deviceProductId) {
        public ChatContext(List<String> recentUserMessages, List<String> productIds) {
            this(recentUserMessages, productIds, null, null, null);
        }
    }

    public record ChatResponse(String reply, String provider, String status, List<ProductCard> products,
                               Comparison comparison, List<Accessory> accessories,
                               List<Accessory> compatibilityChecks, ConversationContext conversation,
                               List<ChoiceGroup> choices, Long bundleTotal) {
        public ChatResponse(String reply, String provider, String status, List<ProductCard> products,
                            Comparison comparison, List<Accessory> accessories, List<Accessory> compatibilityChecks,
                            ConversationContext conversation) {
            this(reply, provider, status, products, comparison, accessories, compatibilityChecks, conversation, List.of(), null);
        }
        public ChatResponse(String reply, String provider, String status, List<ProductCard> products,
                            Comparison comparison, List<Accessory> accessories) {
            this(reply, provider, status, products, comparison, accessories, List.of(), null);
        }
    }

    public record ProductCard(String id, String slug, String name, String image, long price, int stockQty,
                              boolean canAddToCart) {
        public static ProductCard from(ProductResponse product) {
            return new ProductCard(product.id(), product.slug(), product.name(), product.image(), product.price(),
                    product.stockQty(), product.active() && product.stockQty() > 0);
        }
    }

    public record Comparison(List<String> productIds, List<ComparisonRow> rows, List<String> criteria,
                             String preferredProductId, List<String> notes, List<MissingSpecs> missingSpecs) {}
    public record ComparisonRow(String key, String label, Map<String, Object> values) {}
    public record MissingSpecs(String productId, List<String> keys) {}
    public record Accessory(String deviceProductId, String accessoryProductId, String compatibilityStatus,
                            String reason, List<String> conditions, List<SpecEvidence> evidence) {}
    public record SpecEvidence(String publisher, String model, String url, String accessedOn) {}
    public record ConversationContext(String deviceProductId, boolean reset) {
        public ConversationContext(String deviceProductId) { this(deviceProductId, false); }
    }
    public record ChoiceGroup(String label, List<Choice> items, String action) {}
    public record Choice(String id, String sku, String name, long price, int stockQty, List<String> facts) {}
}
