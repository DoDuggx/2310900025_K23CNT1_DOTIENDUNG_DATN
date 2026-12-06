package vn.novamart.service;

import java.text.NumberFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import vn.novamart.dto.AiChatDtos.ChatContext;
import vn.novamart.dto.AiChatDtos.ChatRequest;
import vn.novamart.dto.AiChatDtos.ChatResponse;
import vn.novamart.dto.AiChatDtos.ProductCard;
import vn.novamart.dto.ProductResponse;
import vn.novamart.exception.AiException;
import vn.novamart.exception.AiException.Reason;
import vn.novamart.integration.gemini.GeminiClient;
import vn.novamart.integration.gemini.GeminiProperties;

@Service
public class AiChatService {
    private static final Set<String> SPEC_KEYS = Set.of(
            "bo xu ly", "chip", "cpu", "gpu", "bo nho", "ram", "o cung", "ssd", "man hinh",
            "camera", "camera chinh", "pin", "thoi luong pin", "sac", "cong", "ket noi", "kich thuoc",
            "cong suat", "dung luong", "do phan giai", "tam nen", "layout", "tuong thich");
    private static final String GEMINI = "gemini";
    private static final String LOCAL = "novamart";

    private final AiCatalogSearch catalog;
    private final GeminiClient gemini;
    private final GeminiProperties properties;
    private final AiProductAdviceService advice;

    public AiChatService(AiCatalogSearch catalog, GeminiClient gemini, GeminiProperties properties, AiProductAdviceService advice) {
        this.catalog = catalog;
        this.gemini = gemini;
        this.properties = properties;
        this.advice = advice;
    }

    public ChatResponse chat(ChatRequest request) {
        String message = request.message().strip();
        if (AiInputPolicy.blocked(message)) return empty("blocked", LOCAL, false);

        ChatContext context = request.context();
        var history = context == null || context.recentUserMessages() == null ? List.<String>of()
                : context.recentUserMessages().stream().map(String::strip).filter(text -> !AiInputPolicy.blocked(text)).toList();
        var advanced = advice.tryChat(message, history, context);
        if (advanced.isPresent()) return advanced.get();
        var contextIds = context == null || context.productIds() == null ? List.<Long>of()
                : context.productIds().stream().map(AiChatService::parseId).distinct().toList();
        var validContext = catalog.current(contextIds).keySet().stream().map(Long::valueOf).toList();
        var selection = catalog.find(message, history, validContext, properties.maxCandidates());
        var candidates = selection.products();
        if (candidates.size() == 1 && candidates.getFirst().stockQty() == 0
                && selection.explicitlyNamedIds().contains(candidates.getFirst().id())) {
            String id = candidates.getFirst().id();
            var fresh = catalog.current(List.of(parseId(id))).get(id);
            if (fresh == null || !AiCatalogSearch.withinBudget(fresh, selection.budget())) {
                return empty("no_matches", LOCAL, selection.budget() != null);
            }
            if (fresh.stockQty() == 0) return answered(List.of(fresh), "availability", LOCAL);
            candidates = List.of(fresh);
        }
        var allowed = candidates.stream().map(ProductResponse::id).collect(Collectors.toUnmodifiableSet());
        var decision = gemini.select(Map.of("question", message, "recentUserMessages", history,
                "catalog", candidates.stream().map(AiChatService::forProvider).toList(),
                "maximumPriceVnd", selection.budget() == null ? "unspecified" : selection.budget(),
                "namedProductIds", selection.explicitlyNamedIds().stream()
                        .filter(allowed::contains).sorted().toList()));
        if (!"answered".equals(decision.status())) return empty(decision.status(), GEMINI, selection.budget() != null);

        if (decision.productIds().isEmpty() || !allowed.containsAll(decision.productIds())) {
            throw new AiException(Reason.INVALID_RESPONSE);
        }
        var current = catalog.current(decision.productIds().stream().map(AiChatService::parseId).toList());
        var usable = decision.productIds().stream().filter(current::containsKey).map(current::get)
                .filter(p -> p.stockQty() > 0 || selection.explicitlyNamedIds().contains(p.id()))
                .filter(p -> AiCatalogSearch.withinBudget(p, selection.budget())).toList();
        if (usable.isEmpty()) return empty("no_matches", LOCAL, selection.budget() != null);

        return answered(usable, decision.focus(), GEMINI);
    }

    private static ChatResponse answered(List<ProductResponse> products, String focus, String provider) {
        String reply = products.stream().map(product -> describe(product, focus))
                .collect(Collectors.joining("\n"));
        return new ChatResponse(reply, provider, "answered", products.stream().map(ProductCard::from).toList(), null, List.of());
    }

    static long parseId(String id) {
        try {
            return Long.parseLong(id);
        } catch (NumberFormatException exception) {
            throw new AiException(Reason.INVALID_REQUEST);
        }
    }

    private static Map<String, Object> forProvider(ProductResponse product) {
        return Map.of("id", product.id(), "sku", safeText(product.sku()), "name", safeText(product.name()),
                "categoryId", safeText(product.categoryId()), "brand", safeText(product.brand()),
                "priceVnd", product.price(), "stockQty", product.stockQty(), "specs", verifiedSpecs(product));
    }

    private static Map<String, Object> verifiedSpecs(ProductResponse product) {
        var facts = new LinkedHashMap<String, Object>();
        if (product.specs() == null) return facts;
        product.specs().entrySet().stream().filter(entry -> SPEC_KEYS.contains(AiInputPolicy.normalize(entry.getKey())))
                .sorted(Map.Entry.comparingByKey()).limit(8).forEach(entry -> {
                    if (entry.getValue() instanceof Number number) facts.put(entry.getKey(), number);
                    if (entry.getValue() instanceof String value) {
                        String safe = safeText(value);
                        if (!safe.isBlank()) facts.put(entry.getKey(), safe);
                    }
                });
        return facts;
    }

    private static String safeText(String input) {
        if (input == null || AiInputPolicy.blocked(input)) return "";
        return input.codePointCount(0, input.length()) <= 160 ? input : input.substring(0, input.offsetByCodePoints(0, 160));
    }

    private static String describe(ProductResponse product, String focus) {
        String price = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN")).format(product.price());
        String stock = product.stockQty() > 0 ? "còn " + product.stockQty() + " sản phẩm." : "tạm hết hàng.";
        String summary = product.name() + " — " + price + " đ, " + stock;
        if (product.stockQty() == 0 || "price".equals(focus) || "availability".equals(focus)) return summary;
        var specs = verifiedSpecs(product);
        if (specs.isEmpty()) return summary + " Danh mục chưa có dữ liệu thông số phù hợp.";
        return summary + " " + specs.entrySet().stream().limit(5).map(entry -> entry.getKey() + " " + entry.getValue())
                .collect(Collectors.joining(", ")) + ".";
    }

    private static ChatResponse empty(String status, String provider, boolean hasBudget) {
        String reply = switch (status) {
            case "blocked" -> "Nova chỉ hỗ trợ tư vấn mua sắm. Bạn hãy gửi một câu hỏi về sản phẩm và tránh đưa thông tin riêng tư.";
            case "out_of_scope" -> "Nova hỗ trợ tư vấn thiết bị công nghệ và mua sắm tại NovaMart. Bạn đang quan tâm đến thiết bị nào?";
            case "no_matches" -> hasBudget
                    ? "Nova chưa tìm thấy sản phẩm phù hợp với yêu cầu và ngân sách trong danh mục hiện tại."
                    : "Nova chưa tìm thấy sản phẩm phù hợp trong danh mục hiện tại. Bạn có thể kiểm tra tên hoặc mã sản phẩm.";
            case "needs_clarification" -> "Bạn cho Nova biết loại thiết bị, nhu cầu sử dụng hoặc ngân sách để tìm sản phẩm phù hợp nhé.";
            default -> throw new AiException(Reason.INVALID_RESPONSE);
        };
        return new ChatResponse(reply, provider, status, List.of(), null, List.of());
    }
}
