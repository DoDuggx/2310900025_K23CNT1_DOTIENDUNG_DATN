package vn.novamart.service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

record AiShoppingIntent(String question, Mode mode, boolean priceOnly, boolean rankRam, boolean goal,
                       List<String> references, Set<String> accessoryKinds) {
    private static final Pattern COMPARE = Pattern.compile("\\b(?:so sanh|doi chieu|phan van giua|chon giua)\\b");
    private static final Pattern BETTER = Pattern.compile("\\b(?:may|mau|laptop|dien thoai|phu kien|cai|con) nao\\b.{0,100}\\bhon\\b");
    private static final Pattern ACCESSORY = Pattern.compile("\\b(?:phu kien|tuong thich|dung duoc voi|ghep noi voi)\\b");
    private static final Pattern BUNDLE = Pattern.compile("\\b(?:mua|ca|combo|mot bo|bo thiet bi|bo laptop|bo may tinh)\\b");
    private static final Pattern ALTERNATIVE = Pattern.compile("\\b(?:co (?:may|mau|con|loai|cai) nao|loai nao khac)\\b.*\\b(?:khac|re hon|manh hon)\\b|\\b(?:mau khac|may khac|loai khac|loai nao khac|re hon mot chut|may manh hon)\\b");
    private static final Pattern CONTINUATION = Pattern.compile(
            "\\b(?:(?:mau|may|con|cai|san pham|thiet bi) (?:do|nay|kia|vua chon|tren)|ca hai|"
                    + "ngan sach cua toi|ngan sach cu|tu van tiep|quay lai|re hon|manh hon|doi muc dich|"
                    + "doi ngan sach|giam ngan sach|tang ngan sach|van|chuyen sang|doi nhu cau|gio chu yeu|gio uu tien)\\b");
    private static final Pattern CHOOSE = Pattern.compile("\\b(?:(?:toi|minh|em) (?:muon )?chon|(?:toi|minh|em) lay)\\b");
    private static final Pattern SPLIT = Pattern.compile("\\s+(?:so voi|va|voi|vs\\.?|versus)\\s+");
    private static final Pattern TRAILER = Pattern.compile("\\b(?:ve|de|cho nhu cau|trong ngan sach)\\b.*$");
    private static final Map<String, String> KINDS = Map.ofEntries(
            Map.entry("chuot", "mouse"), Map.entry("ban phim", "keyboard"), Map.entry("man hinh", "monitor"),
            Map.entry("tai nghe", "headphones"), Map.entry("dong ho", "watch"), Map.entry("apple watch", "watch"),
            Map.entry("pin du phong", "power"), Map.entry("anker", "power"), Map.entry("sac", "power"));
    private static final Pattern NON_MODEL = Pattern.compile(
            "\\b(?:goi y|phu kien|tuong thich|dung duoc|ghep noi|su dung|voi|cho|duoc|may nao|mau nao|"
                    + "choi game|lap trinh|phu hop hon|re hon|cao hon|nao tot hon|vua tu van|vua noi|vua goi y|"
                    + "minh thich|trong ngan sach|ngan sach|chuot|ban phim|tai nghe|man hinh|dong ho|pin du phong|sac|"
                    + "so sanh|doi chieu|lon hon|tot hon|hon|may do|mau do|cao|ram|gia|nhat)\\b");

    enum Mode { COMPARISON, ACCESSORIES, BUNDLE, CHOOSE, GENERAL }

    static AiShoppingIntent of(String message, List<String> history, boolean deviceInContext) {
        return of(message, history, deviceInContext, false);
    }

    static AiShoppingIntent of(String message, List<String> history, boolean deviceInContext, boolean comparisonInContext) {
        String question = AiInputPolicy.normalize(message).replaceAll("\\s+", " ").strip();
        boolean price = question.matches("(?s).*\\b(?:re hon|re nhat|gia thap hon|gia tot hon)\\b.*");
        boolean ram = question.matches("(?s).*\\bram\\b.*\\b(?:cao hon|lon hon|nhieu hon)\\b.*");
        boolean goal = AiCatalogSearch.hasUseCase(question) || word(question, "ngan sach");
        var kinds = KINDS.entrySet().stream().filter(pair -> word(question, pair.getKey())).map(Map.Entry::getValue)
                .collect(Collectors.toUnmodifiableSet());
        boolean bundle = AiCatalogSearch.hasPrimaryDevice(question) && !kinds.isEmpty() && word(question, "va")
                && BUNDLE.matcher(question).find();
        boolean compare = COMPARE.matcher(question).find() || BETTER.matcher(question).find() && !alternative(question)
                || comparisonInContext && question.matches("^(?:may|mau|con|cai) nao (?:phu hop|thich hop).*");
        boolean followBudget = deviceInContext && (question.matches("(?s).*\\b(?:ngan sach|gioi han gia)\\b.*")
                || AiCatalogSearch.budget(question) != null)
                && !AiCatalogSearch.hasShoppingTarget(question)
                && !history.isEmpty() && ACCESSORY.matcher(AiInputPolicy.normalize(history.getLast())).find();
        Mode mode = compare ? Mode.COMPARISON : bundle ? Mode.BUNDLE
                : ACCESSORY.matcher(question).find() || followBudget ? Mode.ACCESSORIES
                : CHOOSE.matcher(question).find() ? Mode.CHOOSE : Mode.GENERAL;
        var refs = List.<String>of();
        if (mode == Mode.COMPARISON && COMPARE.matcher(question).find()) {
            String raw = COMPARE.split(question, 2)[1].strip();
            raw = TRAILER.matcher(raw).replaceFirst("").strip();
            refs = java.util.Arrays.stream(SPLIT.split(raw, 5)).map(String::strip).filter(ref -> !ref.isEmpty()).toList();
        } else if (mode == Mode.CHOOSE) {
            refs = List.of(CHOOSE.split(question, 2)[1].strip());
        }
        return new AiShoppingIntent(question, mode, price, ram, goal, refs, kinds);
    }

    static boolean alternative(String question) {
        return ALTERNATIVE.matcher(question).find();
    }

    static boolean continues(String question) {
        return CONTINUATION.matcher(question).find() || alternative(question)
                || (!AiCatalogSearch.hasShoppingTarget(question)
                && (AiCatalogSearch.budget(question) != null || word(question, "con hang khong") || word(question, "gia bao nhieu")));
    }

    boolean referToAccessories() {
        return word(question, "phu kien") || !accessoryKinds.isEmpty();
    }

    static String referenceText(String span) {
        return NON_MODEL.matcher(AiCatalogSearch.withoutMoney(span)).replaceAll(" ").strip();
    }

    static boolean word(String phrase, String word) {
        return Pattern.compile("\\b" + Pattern.quote(word) + "\\b").matcher(phrase).find();
    }
}
