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
import vn.novamart.dto.AiChatDtos.Choice;
import vn.novamart.dto.AiChatDtos.ChoiceGroup;
import vn.novamart.dto.AiChatDtos.ConversationContext;
import vn.novamart.dto.AiChatDtos.ProductCard;
import vn.novamart.dto.ProductResponse;
import vn.novamart.exception.AiException;
import vn.novamart.exception.AiException.Reason;
import vn.novamart.integration.gemini.GeminiClient;
import vn.novamart.integration.gemini.GeminiClient.Decision;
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
        String question = AiInputPolicy.normalize(message);
        if (question.matches(".*\\b(?:shop (?:minh )?ban gi|chao nova|nova (?:co the )?giup gi)\\b.*")
                && !AiCatalogSearch.hasShoppingTarget(question)) {
            return new ChatResponse("Chào bạn! NovaMart có laptop, điện thoại và phụ kiện công nghệ. Bạn đang tìm thiết bị cho nhu cầu nào?",
                    LOCAL, "answered", List.of(), null, List.of());
        }

        ChatContext context = request.context();
        var history = context == null || context.recentUserMessages() == null ? List.<String>of()
                : context.recentUserMessages().stream().map(String::strip).filter(text -> !AiInputPolicy.blocked(text)).toList();
        var advanced = advice.tryChat(message, history, context);
        if (advanced.isPresent()) return advanced.get();
        boolean continuation = AiShoppingIntent.continues(question) && !AiCatalogSearch.hasExplicitCategory(question);
        var contextIds = !continuation || context == null || context.productIds() == null ? List.<Long>of()
                : context.productIds().stream().map(AiChatService::parseId).distinct().toList();
        var currentContext = contextIds.isEmpty() ? Map.<String, ProductResponse>of() : catalog.current(contextIds);
        var validContext = currentContext.keySet().stream().map(Long::valueOf).toList();
        var relevant = continuation ? history.stream().filter(previous -> AiShoppingIntent.of(previous, List.of(), false).mode()
                == AiShoppingIntent.Mode.GENERAL).toList() : List.<String>of();
        String query = resolveFollowUp(message, question, relevant, currentContext);
        var selection = catalog.find(query, relevant, validContext, properties.maxCandidates());
        var candidates = selection.products().stream().filter(item -> AiAccessoryCompatibility.safe(item) != null)
                .filter(item -> !AiShoppingIntent.alternative(question) || !currentContext.containsKey(item.id())).toList();
        if (candidates.isEmpty() && (AiCatalogSearch.hasShoppingTarget(AiInputPolicy.normalize(query))
                || AiShoppingIntent.alternative(question))) {
            return withScope(empty("no_matches", LOCAL, selection.budget() != null), continuation);
        }
        if (candidates.isEmpty() && selection.budget() != null) {
            return withScope(empty("needs_clarification", LOCAL, true), continuation);
        }
        String lookup = question.matches(".*\\b(?:gia|bao nhieu)\\b.*") ? "price"
                : question.contains("con hang") ? "stock"
                : !AiCatalogSearch.hasUseCase(question) && !continuation
                && question.matches(".*\\b(?:[a-z]+[0-9]+|[0-9]+[a-z]+)\\b.*") ? "choose" : "";
        if (!lookup.isEmpty() && candidates.size() > 1 && !AiShoppingIntent.alternative(question)
                && selection.explicitlyNamedIds().size() != 1 && selection.budget() == null) {
            return new ChatResponse("Nova tìm thấy nhiều phiên bản. Bạn chọn mẫu theo tên hoặc số thứ tự nhé.",
                    LOCAL, "needs_clarification", List.of(), null, List.of(), List.of(),
                    new ConversationContext(null, true), List.of(choiceGroup("Sản phẩm", candidates, lookup)), null);
        }
        if (candidates.size() == 1 && candidates.getFirst().stockQty() == 0
                && selection.explicitlyNamedIds().contains(candidates.getFirst().id())) {
            String id = candidates.getFirst().id();
            var fresh = catalog.current(List.of(parseId(id))).get(id);
            if (fresh == null || !AiCatalogSearch.withinBudget(fresh, selection.budget())) {
                return empty("no_matches", LOCAL, selection.budget() != null);
            }
            if (fresh.stockQty() == 0) return withScope(answered(List.of(fresh),
                    new Decision("answered", "availability", List.of(fresh.id())), LOCAL, selection.budget(), query), continuation);
            candidates = List.of(fresh);
        }
        var allowed = candidates.stream().map(ProductResponse::id).collect(Collectors.toUnmodifiableSet());
        var evidenceKeys = candidates.stream().flatMap(product -> verifiedSpecs(product).keySet().stream())
                .map(AiInputPolicy::normalize).distinct().sorted().toList();
        var decision = gemini.select(Map.of("question", message, "resolvedRequest", query, "recentUserMessages", relevant,
                "catalog", candidates.stream().map(AiChatService::forProvider).toList(),
                "candidateIds", allowed.stream().sorted().toList(), "availableEvidenceKeys", evidenceKeys,
                "maximumPriceVnd", selection.budget() == null ? "unspecified" : selection.budget(),
                "namedProductIds", selection.explicitlyNamedIds().stream()
                        .filter(allowed::contains).sorted().toList()));
        if (!"answered".equals(decision.status())) {
            return withScope(empty(decision.status(), GEMINI, selection.budget() != null), continuation);
        }

        if (decision.productIds().isEmpty() || !allowed.containsAll(decision.productIds())) {
            throw AiException.invalidResponse("selection-unknown-product-id");
        }
        if (!evidenceKeys.containsAll(decision.evidenceKeys())) throw AiException.invalidResponse("selection-unknown-evidence-key");
        var current = catalog.current(decision.productIds().stream().map(AiChatService::parseId).toList());
        var usable = decision.productIds().stream().filter(current::containsKey).map(current::get)
                .filter(p -> AiAccessoryCompatibility.safe(p) != null)
                .filter(p -> p.stockQty() > 0 || selection.explicitlyNamedIds().contains(p.id()))
                .filter(p -> AiCatalogSearch.withinBudget(p, selection.budget())).toList();
        if (usable.isEmpty()) return withScope(empty("no_matches", LOCAL, selection.budget() != null), continuation);

        return withScope(answered(usable, decision, GEMINI, selection.budget(), query), continuation);
    }

    private static String resolveFollowUp(String message, String question, List<String> history,
                                          Map<String, ProductResponse> current) {
        boolean cheaper = question.contains("re hon") && AiShoppingIntent.alternative(question);
        boolean adjustment = AiShoppingIntent.alternative(question) || AiCatalogSearch.budget(question) != null
                || AiCatalogSearch.hasUseCase(question);
        if (!adjustment || history.isEmpty() && current.isEmpty()) return message;
        var earlier = history.reversed().stream().map(AiInputPolicy::normalize)
                .filter(AiCatalogSearch::hasShoppingTarget).findFirst().orElse("");
        String scope = AiCatalogSearch.hasUseCase(question) ? AiCatalogSearch.deviceScope(earlier)
                : AiCatalogSearch.withoutMoney(earlier);
        if (scope.isBlank()) scope = current.values().stream().map(p -> AiComparisonFacts.group(p))
                .map(group -> "phone".equals(group) ? "dien thoai" : "laptop".equals(group) ? "laptop" : "")
                .filter(s -> !s.isBlank()).findFirst().orElse("");
        Long inherited = AiCatalogSearch.budget(question) == null ? AiCatalogSearch.budget(earlier) : null;
        long ceiling = cheaper ? current.values().stream().filter(AiComparisonFacts::device)
                .mapToLong(ProductResponse::price).min().orElse(0L) - 1 : -1;
        return message + " " + scope + (inherited == null ? "" : " toi da " + inherited + " vnd")
                + (ceiling > 0 ? " toi da " + ceiling + " vnd" : "");
    }

    private static ChatResponse withScope(ChatResponse response, boolean continuation) {
        if (continuation) return response;
        return new ChatResponse(response.reply(), response.provider(), response.status(), response.products(), response.comparison(),
                response.accessories(), response.compatibilityChecks(), new ConversationContext(null, true),
                response.choices(), response.bundleTotal());
    }

    static ChoiceGroup choiceGroup(String label, List<ProductResponse> items, String action) {
        var choices = items.stream().filter(p -> AiAccessoryCompatibility.safe(p) != null)
                .limit(4).map(p -> new Choice(p.id(), safeText(p.sku()), safeText(p.name()), p.price(), p.stockQty(),
                        verifiedSpecs(p).entrySet().stream().limit(2).map(e -> e.getKey() + " " + e.getValue()).toList())).toList();
        return new ChoiceGroup(safeText(label), choices, action);
    }

    private static ChatResponse answered(List<ProductResponse> products, Decision decision, String provider, Long budget, String query) {
        String reply = products.stream().map(product -> describe(product, decision))
                .collect(Collectors.joining("\n"));
        if ("recommendation".equals(decision.focus())) {
            String opening = switch (decision.framing()) {
                case "budget" -> budget == null ? "Nova gợi ý bạn cân nhắc các mẫu sau."
                        : (AiCatalogSearch.approximate(AiInputPolicy.normalize(query)) ? "Với mức dự kiến khoảng " : "Trong ngân sách ")
                        + amount(budget) + " đ, bạn có thể cân nhắc:";
                case "priorities" -> "Theo nhu cầu của bạn, Nova ưu tiên những mẫu có thông số sau:";
                case "tradeoffs" -> "Bạn có thể cân nhắc từng mẫu theo các thông số và mức giá dưới đây:";
                default -> "Nova tìm thấy các lựa chọn này trong kho:";
            };
            reply = opening + "\n\n" + reply;
            if (AiCatalogSearch.gaming(AiInputPolicy.normalize(query))) {
                reply += "\n\nNova có thể đối chiếu cấu hình trong kho. Catalog chưa có kết quả đo FPS cho từng game.";
            }
        }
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

    private static String amount(long value) {
        return NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN")).format(value);
    }

    private static String describe(ProductResponse product, Decision decision) {
        String price = amount(product.price());
        String stock = product.stockQty() > 0 ? "còn " + product.stockQty() + " sản phẩm." : "tạm hết hàng.";
        String summary = product.name() + " — " + price + " đ, " + stock;
        if (product.stockQty() == 0 || Set.of("price", "availability").contains(decision.focus())) return summary;
        var specs = verifiedSpecs(product);
        if (specs.isEmpty()) return summary + " Danh mục chưa có dữ liệu thông số phù hợp.";
        var notes = decision.evidenceKeys().isEmpty() ? specs.entrySet().stream().limit(3).toList()
                : decision.evidenceKeys().stream().flatMap(key -> specs.entrySet().stream()
                        .filter(entry -> key.equals(AiInputPolicy.normalize(entry.getKey())))).toList();
        if (notes.isEmpty()) return summary + " Chưa có thông số xác minh cho tiêu chí đang xét.";
        return summary + " Bạn có thể đối chiếu " + notes.stream().map(entry -> entry.getKey() + " " + entry.getValue())
                .collect(Collectors.joining(", ")) + ".";
    }

    private static ChatResponse empty(String status, String provider, boolean hasBudget) {
        String reply = switch (status) {
            case "blocked" -> "Nova chỉ hỗ trợ tư vấn mua sắm. Bạn hãy gửi một câu hỏi về sản phẩm và tránh đưa thông tin riêng tư.";
            case "out_of_scope" -> "Nova hỗ trợ tư vấn thiết bị công nghệ và mua sắm tại NovaMart. Bạn đang quan tâm đến thiết bị nào?";
            case "no_matches" -> hasBudget
                    ? "Nova chưa tìm thấy sản phẩm phù hợp với yêu cầu và ngân sách trong kho. Bạn muốn giữ ngân sách và đổi tiêu chí nào?"
                    : "Nova chưa tìm thấy sản phẩm phù hợp trong kho. Bạn có thể gửi tên mẫu hoặc cho Nova thêm một tiêu chí.";
            case "needs_clarification" -> "Bạn cho Nova biết loại thiết bị, nhu cầu sử dụng hoặc ngân sách để tìm sản phẩm phù hợp nhé.";
            default -> throw AiException.invalidResponse("unsupported-response-status");
        };
        return new ChatResponse(reply, provider, status, List.of(), null, List.of());
    }
}
