package vn.novamart.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.novamart.dto.ProductResponse;
import vn.novamart.entity.Product;
import vn.novamart.repository.ProductRepository;

@Service
@Transactional(readOnly = true)
public class AiCatalogSearch {
    private static final int SEARCH_LIMIT = 96;
    private static final int SEARCH_TERMS = 24;
    private static final Pattern WORD_SEPARATOR = Pattern.compile("[^a-z0-9]+");
    private static final Pattern BUDGET = Pattern.compile(
            "(?<![a-z0-9])(?:(duoi|thap hon|khong qua|toi da|tro xuong|toi|tam|khoang|ngan sach|budget|under|up to)\\s+)?"
                    + "(\\d{1,3}(?:[., ]\\d{3})+|\\d+(?:[.,]\\d{1,2})?)"
                    + "[ \\t]*(trieu|tr|k|dong|vnd|₫|đ)?(?![a-z0-9])");
    private static final Pattern FOLLOW_UP = Pattern.compile(
            "\\b(?:no|nay|do|cai do|mau do|mau nay|chung|ca hai|san pham tren|con hang khong|gia bao nhieu)\\b");
    private static final Set<String> COMMON_WORDS = Set.of(
            "xin", "chao", "toi", "minh", "ban", "em", "anh", "cho", "hoi", "tu", "van", "tim", "can", "mua", "nen",
            "giup", "ve", "co", "khong", "dang", "bao", "nhieu", "con", "hang", "ton", "kho", "gia", "la",
            "gi", "nao", "mot", "vai", "nhung", "cac", "san", "pham", "trong", "tai", "cua", "novamart", "voi", "va",
            "duoi", "khoang", "tam", "ngan", "sach", "thap", "hon", "da", "phu", "hop", "nhat", "loai", "mau",
            "muon", "biet", "thong", "tin", "so", "ky", "thuat", "cau", "hinh", "xem", "hay", "duoc", "day",
            "nay", "the", "hien", "gio", "su", "dung", "nhu", "yeu", "please", "find", "under", "what",
            "is", "for", "and", "at", "about", "technology", "shop", "de", "tot", "them", "sanh", "giua", "do",
            "dong", "vnd", "may", "re", "tien", "hai", "truoc", "roi", "lan", "noi", "tren");
    private static final Map<String, Set<String>> CATEGORY_ALIASES = Map.ofEntries(
            Map.entry("laptop", Set.of("laptop", "gaming")),
            Map.entry("may tinh xach tay", Set.of("laptop", "gaming")),
            Map.entry("dien thoai", Set.of("phone")),
            Map.entry("smartphone", Set.of("phone")),
            Map.entry("tai nghe", Set.of("audio", "mobile-audio")),
            Map.entry("man hinh", Set.of("monitor", "workstation")),
            Map.entry("ban phim", Set.of("keyboard", "accessory")),
            Map.entry("chuot", Set.of("mouse", "accessory")),
            Map.entry("pin du phong", Set.of("power-bank", "accessory")),
            Map.entry("dong ho", Set.of("wearable")),
            Map.entry("phu kien", Set.of("accessory", "keyboard", "mouse", "power-bank")));
    private static final Map<String, Set<String>> NEEDS = Map.of(
            "lap trinh", Set.of("laptop", "gaming"), "hoc tap", Set.of("laptop", "gaming"),
            "do hoa", Set.of("laptop", "gaming"), "choi game", Set.of("gaming", "laptop"),
            "van phong", Set.of("laptop", "workstation", "monitor"));

    private final ProductRepository products;

    public AiCatalogSearch(ProductRepository products) {
        this.products = products;
    }

    public Selection find(String message, List<String> history, List<Long> contextIds, int maxCandidates) {
        String normalized = AiInputPolicy.normalize(message);
        var budget = budget(normalized);
        String question = words(withoutMoney(normalized));
        var categories = new LinkedHashSet<String>();
        String residual = question;
        for (var group : List.of(CATEGORY_ALIASES, NEEDS)) {
            for (var alias : group.entrySet()) {
                if (containsWords(question, alias.getKey())) {
                    if (group == CATEGORY_ALIASES || categories.isEmpty()) categories.addAll(alias.getValue());
                    residual = (" " + residual + " ").replace(" " + alias.getKey() + " ", " ").strip();
                }
            }
        }
        var terms = terms(residual);
        var identifiers = terms.stream().filter(term -> term.chars().anyMatch(Character::isDigit)).toList();
        var exactOrPossible = terms.isEmpty() && categories.isEmpty() ? List.<ProductResponse>of()
                : search(terms, categories).stream().filter(Product::isActive).map(ProductResponse::from).toList();
        var named = exactOrPossible.stream().filter(p -> named(question, p)).toList();
        var exact = named.stream().filter(p -> question.contains("so sanh") || named.stream()
                .noneMatch(other -> !other.id().equals(p.id()) && other.name().length() > p.name().length()
                        && containsWords(words(AiInputPolicy.normalize(other.name())), words(AiInputPolicy.normalize(p.name())))))
                .toList();
        var exactIds = exact.stream().map(ProductResponse::id).collect(Collectors.toUnmodifiableSet());
        var known = new LinkedHashMap<String, ProductResponse>();
        for (var product : exact) {
            if (withinBudget(product, budget)) known.put(product.id(), product);
        }
        if (exact.isEmpty()) {
            exactOrPossible.stream()
                    .filter(p -> p.stockQty() > 0 && withinBudget(p, budget))
                    .filter(p -> matches(p, terms, categories, identifiers))
                    .sorted(Comparator.comparingInt((ProductResponse p) -> score(p, terms, categories)).reversed()
                            .thenComparingLong(ProductResponse::price).thenComparing(ProductResponse::id))
                    .forEach(p -> known.put(p.id(), p));
            if (terms.isEmpty() && categories.isEmpty() && FOLLOW_UP.matcher(question).find()) {
                current(contextIds).values().stream().filter(p -> p.stockQty() > 0 && withinBudget(p, budget))
                        .forEach(p -> known.putIfAbsent(p.id(), p));
                if (known.isEmpty() && !history.isEmpty()) {
                    var previous = find(history.getLast(), List.of(), List.of(), maxCandidates);
                    previous.products().stream().filter(p -> p.stockQty() > 0 && withinBudget(p, budget))
                            .forEach(p -> known.putIfAbsent(p.id(), p));
                }
            }
        }
        return new Selection(known.values().stream().limit(maxCandidates).toList(), exactIds, budget);
    }

    public Map<String, ProductResponse> current(List<Long> ids) {
        if (ids.isEmpty()) return Map.of();
        return products.findAllById(ids).stream().filter(Product::isActive).map(ProductResponse::from)
                .collect(Collectors.toMap(ProductResponse::id, product -> product));
    }

    public List<ProductResponse> resolveReference(String reference, java.util.function.Predicate<ProductResponse> allowed) {
        String question = words(withoutMoney(AiInputPolicy.normalize(reference)));
        var terms = terms(question);
        if (terms.isEmpty()) return List.of();
        var candidates = search(terms, Set.of()).stream().filter(Product::isActive)
                .map(ProductResponse::from).filter(allowed).filter(p -> !AiInputPolicy.blocked(p.name())).toList();
        var exactSkus = candidates.stream().filter(p -> question.equals(words(AiInputPolicy.normalize(p.sku())))).toList();
        if (!exactSkus.isEmpty()) return exactSkus;
        var skus = candidates.stream().filter(p -> containsWords(question, words(AiInputPolicy.normalize(p.sku())))).toList();
        if (!skus.isEmpty()) return skus;
        var names = candidates.stream().filter(p -> containsWords(question, words(AiInputPolicy.normalize(p.name())))).toList();
        if (!names.isEmpty()) {
            return names.stream().filter(p -> names.stream().noneMatch(other -> !other.id().equals(p.id())
                    && other.name().length() > p.name().length()
                    && containsWords(words(AiInputPolicy.normalize(other.name())), words(AiInputPolicy.normalize(p.name())))))
                    .toList();
        }
        return candidates.stream().filter(p -> terms.stream().allMatch(term -> containsWords(catalogWords(p), term))).toList();
    }

    static boolean hasReferenceTerms(String reference) {
        return !terms(words(withoutMoney(AiInputPolicy.normalize(reference)))).isEmpty();
    }

    private List<Product> search(List<String> terms, Set<String> categories) {
        return products.findAll((root, query, builder) -> {
            var options = new ArrayList<Predicate>();
            if (!categories.isEmpty()) options.add(root.get("category").get("id").in(categories));
            for (String term : terms) {
                for (String field : List.of("name", "brand", "sku", "slug")) {
                    options.add(builder.like(builder.lower(root.get(field)), "%" + term + "%"));
                }
            }
            return builder.and(builder.isTrue(root.get("active")), builder.or(options.toArray(Predicate[]::new)));
        }, PageRequest.of(0, SEARCH_LIMIT, Sort.by("id"))).getContent();
    }

    private static boolean named(String question, ProductResponse product) {
        String name = words(AiInputPolicy.normalize(product.name()));
        String sku = words(AiInputPolicy.normalize(product.sku()));
        return (name.length() >= 5 && containsWords(question, name))
                || (sku.length() >= 4 && containsWords(question, sku));
    }

    private static boolean matches(ProductResponse product, List<String> terms, Set<String> categories, List<String> identifiers) {
        String catalog = catalogWords(product);
        if (!identifiers.stream().allMatch(term -> containsWords(catalog, term))) return false;
        if (!categories.isEmpty() && !categories.contains(product.categoryId())) return false;
        return terms.isEmpty() || terms.stream().anyMatch(term -> containsWords(catalog, term));
    }

    private static int score(ProductResponse product, List<String> terms, Set<String> categories) {
        String catalog = catalogWords(product);
        int matches = (int) terms.stream().filter(term -> containsWords(catalog, term)).count();
        return matches * 3 + (categories.contains(product.categoryId()) ? 2 : 0);
    }

    private static String catalogWords(ProductResponse product) {
        return words(AiInputPolicy.normalize(String.join(" ", product.name(), product.sku(), product.brand(), product.slug())));
    }

    private static List<String> terms(String words) {
        return Arrays.stream(words.split(" ")).filter(term -> term.length() >= 2 && !COMMON_WORDS.contains(term))
                .distinct().limit(SEARCH_TERMS).toList();
    }

    private static boolean containsWords(String text, String part) {
        return (" " + text + " ").contains(" " + part + " ");
    }

    private static String words(String value) {
        return WORD_SEPARATOR.matcher(value).replaceAll(" ").strip();
    }

    static String withoutMoney(String normalized) {
        return BUDGET.matcher(normalized).replaceAll(match -> moneyValue(match.group(2), match.group(3)) == null
                ? java.util.regex.Matcher.quoteReplacement(match.group()) : " ");
    }

    static Long budget(String normalized) {
        var matcher = BUDGET.matcher(normalized);
        Long cap = null;
        while (matcher.find()) {
            Long amount = moneyValue(matcher.group(2), matcher.group(3));
            if (amount == null || amount < 1) continue;
            if (Set.of("duoi", "thap hon", "under").contains(matcher.group(1) == null ? "" : matcher.group(1))) {
                amount--;
            }
            cap = cap == null ? amount : Math.min(cap, amount);
        }
        return cap;
    }

    private static Long moneyValue(String digits, String unit) {
        boolean millions = "trieu".equals(unit) || "tr".equals(unit);
        boolean thousands = "k".equals(unit);
        String number = digits.replace(" ", "");
        try {
            if (millions || thousands) {
                return new BigDecimal(number.replace(',', '.')).movePointRight(millions ? 6 : 3).longValueExact();
            }
            String whole = number.replace(".", "").replace(",", "");
            if (unit == null && whole.length() < 6) return null;
            return Long.valueOf(whole);
        } catch (ArithmeticException | NumberFormatException exception) {
            return null;
        }
    }

    static boolean withinBudget(ProductResponse product, Long budget) {
        return budget == null || product.price() <= budget;
    }

    public record Selection(List<ProductResponse> products, Set<String> explicitlyNamedIds, Long budget) {}
}
