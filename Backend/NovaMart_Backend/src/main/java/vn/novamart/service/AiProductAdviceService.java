package vn.novamart.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import vn.novamart.dto.AiChatDtos.Accessory;
import vn.novamart.dto.AiChatDtos.ChatContext;
import vn.novamart.dto.AiChatDtos.ChatResponse;
import vn.novamart.dto.AiChatDtos.ChoiceGroup;
import vn.novamart.dto.AiChatDtos.Comparison;
import vn.novamart.dto.AiChatDtos.ComparisonRow;
import vn.novamart.dto.AiChatDtos.ConversationContext;
import vn.novamart.dto.AiChatDtos.ProductCard;
import vn.novamart.dto.ProductResponse;
import vn.novamart.exception.AiException;
import vn.novamart.exception.AiException.Reason;
import vn.novamart.integration.gemini.GeminiClient;
import vn.novamart.integration.gemini.GeminiProperties;
import vn.novamart.service.AiShoppingIntent.Mode;

@Service
public class AiProductAdviceService {
    private static final int MAX_GROUP = 4;
    private static final Pattern DEVICE_SPLIT = Pattern.compile("\\s+(?:voi|cho)\\s+");
    private static final String CLARIFY_DEVICE = "Bạn muốn tư vấn cho thiết bị nào? Hãy chọn một thiết bị hoặc cho Nova biết tên đầy đủ hay SKU.";
    private static final String CLARIFY_MODEL = "Tên này khớp nhiều sản phẩm. Bạn cho Nova tên đầy đủ hoặc SKU của từng mẫu nhé.";
    private static final String NO_PRODUCT = "Nova chưa tìm thấy sản phẩm được hỏi trong danh mục đang bán. Bạn có thể kiểm tra tên hoặc SKU.";

    private final AiCatalogSearch catalog;
    private final AiAccessoryCompatibility compatibility;
    private final GeminiClient gemini;
    private final GeminiProperties properties;

    public AiProductAdviceService(AiCatalogSearch catalog, AiAccessoryCompatibility compatibility,
                                  GeminiClient gemini, GeminiProperties properties) {
        this.catalog = catalog;
        this.compatibility = compatibility;
        this.gemini = gemini;
        this.properties = properties;
    }

    public Optional<ChatResponse> tryChat(String message, List<String> history, ChatContext input) {
        var intent = AiShoppingIntent.of(message, history, input != null && input.deviceProductId() != null,
                input != null && list(input.comparisonProductIds()).size() >= 2);
        Long currentBudget = AiCatalogSearch.budget(intent.question());
        if (intent.mode() == Mode.GENERAL && currentBudget != null && isBudgetOnly(intent.question())) {
            var prior = history.reversed().stream().map(AiInputPolicy::normalize)
                    .filter(previous -> !isBudgetOnly(previous)).findFirst()
                    .map(previous -> AiShoppingIntent.of(previous, List.of(), false));
            if (prior.isPresent() && prior.get().mode() == Mode.BUNDLE) {
                var bundleIntent = prior.get();
                return Optional.of(bundle(AiCatalogSearch.withoutMoney(bundleIntent.question()) + " " + message,
                        bundleIntent, currentBudget, false));
            }
        }
        if (intent.mode() == Mode.GENERAL) return Optional.empty();
        var context = verifiedContext(input);
        Long budget = budget(intent, history);
        if (intent.mode() != Mode.CHOOSE && budget == null && intent.question().contains("ngan sach cua toi")) {
            return Optional.of(local("needs_clarification", "Bạn cho Nova mức ngân sách tối đa bằng đồng hoặc triệu đồng nhé.",
                    context.deviceId(), List.of()));
        }
        return Optional.of(switch (intent.mode()) {
            case COMPARISON -> compare(message, intent, history, context, budget);
            case ACCESSORIES -> accessories(message, intent, history, context, budget);
            case BUNDLE -> bundle(message, intent, budget, true);
            case CHOOSE -> choose(intent);
            case GENERAL -> throw new IllegalStateException("Expected grounded shopping intent");
        });
    }

    private static boolean isBudgetOnly(String question) {
        return AiCatalogSearch.budget(question) != null && !AiCatalogSearch.hasShoppingTarget(question)
                && !AiCatalogSearch.hasUseCase(question);
    }

    private ChatResponse choose(AiShoppingIntent intent) {
        var matches = catalog.resolveReference(intent.references().getFirst(), AiComparisonFacts::device);
        if (matches.size() > 1) return choices(List.of(AiChatService.choiceGroup(intent.references().getFirst(), matches, "choose")));
        if (matches.isEmpty()) return local("no_matches", NO_PRODUCT, null, List.of());
        var device = matches.getFirst();
        return reply("Nova đã ghi nhận " + device.name() + " cho lượt tư vấn tiếp theo."
                        + (device.stockQty() == 0 ? " Mẫu này đang hết hàng." : ""), "novamart", "answered",
                List.of(device), null, List.of(), List.of(), device.id());
    }

    private ChatResponse compare(String message, AiShoppingIntent intent, List<String> history,
                                 VerifiedContext context, Long budget) {
        List<ProductResponse> items;
        boolean accessoryPrices = intent.priceOnly() && intent.referToAccessories();
        if (intent.references().size() >= 2) {
            var chosen = new LinkedHashMap<String, ProductResponse>();
            var groups = new ArrayList<ChoiceGroup>();
            boolean ambiguous = false;
            boolean missing = false;
            if (intent.references().size() > MAX_GROUP) return local("needs_clarification", "Bạn hãy chọn từ hai đến bốn mẫu để so sánh.", null, List.of());
            for (String reference : intent.references()) {
                var matches = comparisonMatches(reference);
                if (matches.isEmpty()) {
                    missing = true;
                    continue;
                }
                String label = AiShoppingIntent.word(reference, "laptop windows")
                        ? "Laptop khác (kiểm tra hệ điều hành)" : reference;
                groups.add(AiChatService.choiceGroup(label, matches, "compare"));
                ambiguous |= matches.size() > 1;
                chosen.put(matches.getFirst().id(), matches.getFirst());
            }
            if (ambiguous) return choices(missing
                    ? "Nova chưa xác định được một mẫu. Chọn trong danh sách và gửi thêm tên thiết bị muốn so sánh."
                    : "Bạn chọn mẫu theo tên hoặc số thứ tự bên dưới nhé.", missing
                    ? groups.stream().map(group -> new ChoiceGroup(group.label(), group.items(), "choose")).toList() : groups);
            if (missing) return local("no_matches", NO_PRODUCT, null, List.of());
            items = List.copyOf(chosen.values());
        } else {
            if (intent.references().size() == 1
                    && AiCatalogSearch.hasReferenceTerms(AiShoppingIntent.referenceText(intent.references().getFirst()))) {
                return local("needs_clarification", "Bạn cho Nova tên hoặc SKU của mẫu thứ hai muốn so sánh nhé.", context.deviceId(), List.of());
            }
            items = accessoryPrices ? context.accessories() : context.comparison();
            if (items.size() < 2 && !accessoryPrices) items = context.devices();
            if (items.size() < 2 && !accessoryPrices && intent.references().isEmpty()
                    && (AiShoppingIntent.word(intent.question(), "laptop") || AiShoppingIntent.word(intent.question(), "dien thoai"))) {
                items = catalog.find(message, history, List.of(), MAX_GROUP).products().stream()
                        .map(AiAccessoryCompatibility::safe).filter(java.util.Objects::nonNull).toList();
            }
        }
        if (items.size() < 2 || items.size() > MAX_GROUP) {
            return local("needs_clarification", "Bạn cho Nova tên hoặc SKU của hai mẫu muốn so sánh nhé.", context.deviceId(), List.of());
        }
        if (!accessoryPrices && (items.stream().map(AiComparisonFacts::group).distinct().count() != 1
                || !AiComparisonFacts.device(items.getFirst()))) {
            return local("needs_clarification", "Hãy chọn các mẫu cùng nhóm laptop hoặc cùng nhóm điện thoại để đối chiếu thông số.",
                    context.deviceId(), List.of());
        }
        var initialRows = AiComparisonFacts.rows(items, accessoryPrices);
        boolean objectiveRam = !intent.priceOnly() && intent.rankRam() && initialRows.stream()
                .anyMatch(row -> "ram".equals(row.key()) && row.values().values().stream().anyMatch(value -> value != null));
        var criterionKeys = initialRows.stream().filter(row -> !intent.priceOnly() || "price".equals(row.key()))
                .filter(row -> !objectiveRam || "ram".equals(row.key()))
                .filter(row -> row.values().values().stream().anyMatch(value -> value != null))
                .map(ComparisonRow::key).toList();
        var purchasable = intent.priceOnly() || objectiveRam ? List.<String>of() : eligible(items, budget);
        var input = new LinkedHashMap<String, Object>(Map.of("mode", "comparison", "question", message, "recentUserMessages", history,
                "products", items.stream().map(item -> Map.of("id", item.id(), "name", item.name())).toList(),
                "facts", initialRows, "criterionKeys", criterionKeys, "eligibleDeviceIds", purchasable));
        if (intent.priceOnly()) input.put("objectivePrice", true);
        if (objectiveRam) input.put("objectiveRam", true);
        var decision = gemini.advise(input);
        if (decision.criteria().isEmpty() || !criterionKeys.containsAll(decision.criteria()) || !decision.accessoryProductIds().isEmpty()
                || !decision.preferredProductId().isEmpty() && !purchasable.contains(decision.preferredProductId())) {
            throw AiException.invalidResponse("comparison-business-validation");
        }
        items = reload(items);
        if (items.size() < 2) return local("no_matches", "Danh mục vừa thay đổi. Nova cần hai mẫu đang bán để so sánh.", null, List.of());
        var rows = AiComparisonFacts.rows(items, accessoryPrices);
        var keys = new LinkedHashSet<String>();
        if (intent.priceOnly()) keys.add("price");
        if (intent.rankRam() && !accessoryPrices) keys.add("ram");
        keys.addAll(decision.criteria());
        var selected = rows.stream().filter(row -> keys.contains(row.key())).toList();
        var notes = new ArrayList<String>();
        for (var row : selected) notes.add(observation(row, items));
        var preferred = preference(intent, budget, decision.preferredProductId(), items, selected, notes);
        var missing = AiComparisonFacts.missing(items, rows);
        if (!missing.isEmpty()) notes.add("Các ô thiếu thông số được giữ là chưa có dữ liệu.");
        if (!accessoryPrices) notes.add("Các thông số trên chưa đủ để kết luận hiệu năng tổng thể hoặc chất lượng camera.");
        var comparison = new Comparison(items.stream().map(ProductResponse::id).toList(), rows, List.copyOf(keys), preferred,
                List.copyOf(notes), missing);
        var intro = "Nova đối chiếu " + items.stream().map(ProductResponse::name).collect(Collectors.joining(" và ")) + ".";
        return reply(intro + "\n" + String.join("\n", notes), "gemini", "answered", items, comparison, List.of(), List.of(),
                accessoryPrices ? context.deviceId() : null);
    }

    private List<ProductResponse> comparisonMatches(String reference) {
        var matches = catalog.resolveReference(reference, item -> true);
        if (!matches.isEmpty() || !AiShoppingIntent.word(reference, "laptop windows")) return matches;
        return catalog.find("laptop", List.of(), List.of(), properties.maxCandidates()).products().stream()
                .filter(p -> "laptop".equals(AiComparisonFacts.group(p)) && AiAccessoryCompatibility.safe(p) != null)
                .filter(p -> !AiShoppingIntent.word(AiInputPolicy.normalize(p.name()), "macbook")).toList();
    }

    private static String preference(AiShoppingIntent intent, Long budget, String chosen, List<ProductResponse> items,
                                     List<ComparisonRow> facts, List<String> notes) {
        var eligible = eligible(items, budget);
        if (intent.priceOnly()) {
            long min = items.stream().mapToLong(ProductResponse::price).min().orElseThrow();
            var least = items.stream().filter(p -> p.price() == min).toList();
            notes.add(least.size() == 1 ? least.getFirst().name() + " có giá niêm yết thấp nhất." : "Các mẫu giá thấp nhất đang bằng giá.");
            return least.size() == 1 && eligible.contains(least.getFirst().id()) ? least.getFirst().id() : null;
        }
        if (intent.rankRam()) {
            facts.stream().filter(row -> "ram".equals(row.key())).findFirst().ifPresent(row -> {
                var byRam = items.stream().filter(p -> AiComparisonFacts.capacityGb(row.values().get(p.id())) != null)
                        .sorted(java.util.Comparator.comparingLong(p -> -AiComparisonFacts.capacityGb(row.values().get(p.id())))).toList();
                if (byRam.size() != items.size()) notes.add("Chưa đủ dung lượng RAM của các mẫu để xếp hạng.");
                else if (AiComparisonFacts.capacityGb(row.values().get(byRam.get(0).id()))
                        .equals(AiComparisonFacts.capacityGb(row.values().get(byRam.get(1).id())))) notes.add("Dung lượng RAM danh nghĩa cao nhất bằng nhau.");
                else notes.add(byRam.getFirst().name() + " có dung lượng RAM danh nghĩa cao nhất. Kiểu bộ nhớ và hiệu năng cần đánh giá riêng.");
            });
            return null;
        }
        if (!intent.goal() && budget == null) return null;
        if (eligible.isEmpty()) {
            notes.add(budget == null ? "Chưa có mẫu còn hàng trong nhóm so sánh."
                    : "Chưa có mẫu còn hàng đáp ứng giới hạn giá đã nêu.");
            return null;
        }
        if (budget != null && eligible.size() == 1) {
            var only = items.stream().filter(p -> eligible.contains(p.id())).findFirst().orElseThrow();
            notes.add(only.name() + " là mẫu còn hàng duy nhất trong nhóm so sánh đáp ứng giới hạn giá.");
            return only.id();
        }
        if (!eligible.contains(chosen)) return null;
        var usable = facts.stream().filter(row -> !Set.of("price", "stockQty").contains(row.key()))
                .filter(row -> row.values().values().stream().filter(value -> value != null).count() >= 2)
                .filter(row -> row.values().get(chosen) != null).limit(2).toList();
        if (usable.size() < 2) return null;
        var product = items.stream().filter(p -> chosen.equals(p.id())).findFirst().orElseThrow();
        notes.add("Bạn có thể cân nhắc " + product.name() + " nếu ưu tiên "
                + usable.stream().map(row -> row.label() + " " + row.values().get(chosen)).collect(Collectors.joining(" và ")) + ".");
        return chosen;
    }

    private ChatResponse accessories(String message, AiShoppingIntent intent, List<String> history,
                                     VerifiedContext context, Long budget) {
        var targets = referenceMatches(intent.question(), AiComparisonFacts::device);
        if (targets.size() > 1) return choices(List.of(AiChatService.choiceGroup("Thiết bị", targets, "compatibility")));
        var parts = DEVICE_SPLIT.split(intent.question(), 5);
        if (targets.isEmpty() && parts.length > 1
                && AiCatalogSearch.hasReferenceTerms(AiShoppingIntent.referenceText(parts[parts.length - 1]))) {
            return local("no_matches", NO_PRODUCT, null, List.of());
        }
        String deviceId = targets.isEmpty() ? context.deviceId() : targets.getFirst().id();
        if (deviceId == null && context.devices().size() == 1) deviceId = context.devices().getFirst().id();
        if (deviceId == null) return local("needs_clarification", CLARIFY_DEVICE, null, List.of());
        var explicit = referenceMatches(intent.question(), product -> !AiComparisonFacts.device(product));
        if (explicit.size() > 1) return local("needs_clarification", CLARIFY_MODEL, deviceId, List.of());
        String accessoryId = explicit.isEmpty() ? null : explicit.getFirst().id();
        var kinds = accessoryId == null ? intent.accessoryKinds() : Set.<String>of();
        var options = compatibility.options(deviceId, accessoryId, kinds, budget, properties.maxCandidates());
        if (options.eligible().isEmpty()) return noAccessory(options, budget, deviceId);

        var permitted = options.eligible().stream().map(option -> option.product().id()).toList();
        var deviceHistory = !targets.isEmpty() && !deviceId.equals(context.deviceId()) ? List.<String>of() : history;
        var decision = gemini.adviseAccessories(Map.of("mode", "accessories", "question", message,
                "recentUserMessages", deviceHistory,
                "device", Map.of("id", options.device().id(), "name", options.device().name()),
                "criterionKeys", List.of(), "eligibleDeviceIds", List.of(),
                "verifiedAccessories", options.eligible().stream().map(AiAccessoryCompatibility.Option::forProvider).toList()),
                permitted);
        if (decision.accessoryProductIds().isEmpty() || !permitted.containsAll(decision.accessoryProductIds())
                || !decision.criteria().isEmpty() || !decision.preferredProductId().isEmpty()) {
            throw AiException.invalidResponse("compatibility-business-validation");
        }
        var current = compatibility.options(deviceId, accessoryId, kinds, budget, properties.maxCandidates());
        var fresh = current.eligible().stream().collect(Collectors.toMap(option -> option.product().id(), option -> option));
        var selected = new LinkedHashSet<>(decision.accessoryProductIds());
        if (kinds.size() > 1) {
            for (String kind : kinds.stream().sorted().toList()) {
                boolean represented = selected.stream().anyMatch(id -> fresh.containsKey(id) && kind.equals(fresh.get(id).relation().kind()));
                if (!represented && selected.size() < MAX_GROUP) current.eligible().stream()
                        .filter(option -> kind.equals(option.relation().kind()) && permitted.contains(option.product().id()))
                        .findFirst().ifPresent(option -> selected.add(option.product().id()));
            }
        }
        var usable = selected.stream().filter(fresh::containsKey).map(fresh::get).toList();
        if (usable.isEmpty()) return noAccessory(current, budget, deviceId);
        var products = new ArrayList<ProductResponse>();
        products.add(current.device());
        usable.forEach(option -> products.add(option.product()));
        var text = usable.stream().map(option -> {
            var product = option.product();
            var match = option.relation().result();
            String conditions = match.conditions().isEmpty() ? "" : " Điều kiện — " + String.join(" ", match.conditions());
            return product.name() + " — " + vnd(product.price()) + " đ, còn " + product.stockQty()
                    + ". " + match.reason() + conditions;
        }).collect(Collectors.joining("\n"));
        return reply("Phụ kiện có căn cứ cho " + current.device().name() + ".\n" + text, "gemini", "answered",
                products, null, usable.stream().map(option -> option.relation().result()).toList(), List.of(), deviceId);
    }

    private ChatResponse bundle(String message, AiShoppingIntent intent, Long budget, boolean reset) {
        if (budget == null) {
            return new ChatResponse("Bạn dự tính tối đa bao nhiêu cho cả thiết bị và phụ kiện?",
                    "novamart", "needs_clarification", List.of(), null, List.of(), List.of(),
                    new ConversationContext(null, reset));
        }
        var devices = catalog.find(message, List.of(), List.of(), properties.maxCandidates()).products().stream()
                .filter(AiComparisonFacts::device).toList();
        Bundle best = null;
        for (var device : devices) {
            var options = compatibility.options(device.id(), null, intent.accessoryKinds(), budget, properties.maxCandidates());
            if (options.device() == null || options.device().stockQty() <= 0) continue;
            var byKind = new LinkedHashMap<String, AiAccessoryCompatibility.Option>();
            // Compatibility options are sorted by price.
            options.eligible().forEach(option -> byKind.putIfAbsent(option.relation().kind(), option));
            if (!byKind.keySet().containsAll(intent.accessoryKinds())) continue;
            var selected = List.copyOf(byKind.values());
            long total = options.device().price() + selected.stream().mapToLong(option -> option.product().price()).sum();
            if (total <= budget && (best == null || total < best.total())) best = new Bundle(options.device(), selected, total);
        }
        if (best == null) {
            return new ChatResponse("Nova chưa tìm được bộ còn hàng, có căn cứ tương thích và đáp ứng ngân sách này."
                    + " Bạn muốn đổi một món hay điều chỉnh ngân sách?",
                    "novamart", "no_matches", List.of(), null, List.of(), List.of(), new ConversationContext(null, reset));
        }
        var cards = new ArrayList<ProductCard>();
        cards.add(ProductCard.from(best.device()));
        best.options().forEach(option -> cards.add(ProductCard.from(option.product())));
        return new ChatResponse("Nova tìm được một bộ đủ " + cards.size() + " món với tổng giá sản phẩm "
                + vnd(best.total()) + " đ. Bạn có thể xem điều kiện tương thích và tự chọn từng món cần mua.",
                "novamart", "answered", cards, null,
                best.options().stream().map(option -> option.relation().result()).toList(), List.of(),
                new ConversationContext(best.device().id(), reset), List.of(), best.total());
    }

    private static ChatResponse choices(List<ChoiceGroup> groups) {
        return choices("Bạn chọn mẫu theo tên hoặc số thứ tự bên dưới nhé.", groups);
    }

    private static ChatResponse choices(String message, List<ChoiceGroup> groups) {
        return new ChatResponse(message,
                "novamart", "needs_clarification", List.of(), null, List.of(), List.of(),
                new ConversationContext(null, true), groups, null);
    }

    private record Bundle(ProductResponse device, List<AiAccessoryCompatibility.Option> options, long total) {}

    private static ChatResponse noAccessory(AiAccessoryCompatibility.Options options, Long budget, String deviceId) {
        if (options.device() == null) return local("no_matches", NO_PRODUCT, null, List.of());
        var check = options.check();
        if (check != null) {
            String reason = check.reason();
            if (!check.conditions().isEmpty()) reason += " Điều kiện — " + String.join(" ", check.conditions());
            if (options.explicit().stockQty() == 0) reason += " Phụ kiện này hiện đã hết hàng.";
            else if (!AiCatalogSearch.withinBudget(options.explicit(), budget)) reason += " Phụ kiện này vượt giới hạn giá.";
            return local("no_matches", reason, deviceId, List.of(check));
        }
        return local("no_matches", budget == null
                ? "Nova chưa có phụ kiện còn hàng với căn cứ tương thích phù hợp cho thiết bị này."
                : "Nova chưa có phụ kiện còn hàng với căn cứ tương thích phù hợp trong ngân sách.", deviceId, List.of());
    }

    private List<ProductResponse> referenceMatches(String question, Predicate<ProductResponse> allowed) {
        var matches = new LinkedHashMap<String, ProductResponse>();
        for (String part : DEVICE_SPLIT.split(question, 5)) {
            catalog.resolveReference(AiShoppingIntent.referenceText(part), allowed)
                    .forEach(product -> matches.putIfAbsent(product.id(), product));
        }
        return List.copyOf(matches.values());
    }

    private VerifiedContext verifiedContext(ChatContext context) {
        if (context == null) return new VerifiedContext(List.of(), List.of(), List.of(), null);
        var general = list(context.productIds());
        var compare = list(context.comparisonProductIds());
        var accessories = list(context.accessoryProductIds());
        var ids = new LinkedHashSet<String>(general);
        ids.addAll(compare);
        ids.addAll(accessories);
        if (context.deviceProductId() != null) ids.add(context.deviceProductId());
        var current = catalog.current(ids.stream().map(AiChatService::parseId).toList());
        var devices = fromIds(general, current).stream().filter(AiComparisonFacts::device).toList();
        String deviceId = context.deviceProductId();
        var device = deviceId == null ? null : AiAccessoryCompatibility.safe(current.get(deviceId));
        return new VerifiedContext(devices, fromIds(compare, current), fromIds(accessories, current).stream()
                .filter(product -> !AiComparisonFacts.device(product)).toList(),
                device != null && AiComparisonFacts.device(device) ? device.id() : null);
    }

    private List<ProductResponse> reload(List<ProductResponse> original) {
        var ids = original.stream().map(ProductResponse::id).toList();
        return fromIds(ids, catalog.current(ids.stream().map(AiChatService::parseId).toList()));
    }

    private static List<ProductResponse> fromIds(List<String> ids, Map<String, ProductResponse> current) {
        return ids.stream().distinct().filter(current::containsKey).map(current::get).map(AiAccessoryCompatibility::safe)
                .filter(java.util.Objects::nonNull).toList();
    }

    private static List<String> list(List<String> values) {
        return values == null ? List.of() : values;
    }

    private static List<String> eligible(List<ProductResponse> products, Long budget) {
        return products.stream().filter(p -> p.stockQty() > 0 && AiCatalogSearch.withinBudget(p, budget))
                .map(ProductResponse::id).toList();
    }

    private static Long budget(AiShoppingIntent intent, List<String> history) {
        Long amount = AiCatalogSearch.budget(intent.question());
        if (amount != null || !intent.question().contains("ngan sach")) return amount;
        return history.reversed().stream().map(AiInputPolicy::normalize).map(AiCatalogSearch::budget)
                .filter(java.util.Objects::nonNull).findFirst().orElse(null);
    }

    private static String observation(ComparisonRow row, List<ProductResponse> items) {
        return row.label() + " — " + items.stream().map(item -> {
            Object value = row.values().get(item.id());
            String display = switch (row.key()) {
                case "price" -> vnd(item.price()) + " đ";
                case "stockQty" -> item.stockQty() == 0 ? "hết hàng" : Integer.toString(item.stockQty());
                default -> value == null ? "chưa có dữ liệu" : value.toString();
            };
            return item.name() + " " + display;
        }).collect(Collectors.joining(" · ")) + ".";
    }

    private static String vnd(long price) {
        return java.text.NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN")).format(price);
    }

    private static ChatResponse local(String status, String text, String deviceId, List<Accessory> checks) {
        return reply(text, "novamart", status, List.of(), null, List.of(), checks, deviceId);
    }

    private static ChatResponse reply(String text, String provider, String status, List<ProductResponse> items,
                                      Comparison comparison, List<Accessory> accessories, List<Accessory> checks, String deviceId) {
        return new ChatResponse(text, provider, status, items.stream().map(ProductCard::from).toList(),
                comparison, accessories, checks, new ConversationContext(deviceId));
    }

    private record VerifiedContext(List<ProductResponse> devices, List<ProductResponse> comparison,
                                   List<ProductResponse> accessories, String deviceId) {}
}
