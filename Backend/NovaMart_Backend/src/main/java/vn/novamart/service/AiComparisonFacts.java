package vn.novamart.service;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import vn.novamart.dto.AiChatDtos.ComparisonRow;
import vn.novamart.dto.AiChatDtos.MissingSpecs;
import vn.novamart.dto.ProductResponse;

final class AiComparisonFacts {
    private static final Set<String> COMPUTERS = Set.of("laptop", "gaming");
    private static final Pattern CAPACITY = Pattern.compile("(?i)^\\s*(\\d{1,5})\\s*(GB|TB)\\b.*$");
    private static final List<Field> LAPTOP = List.of(
            new Field("cpu", "CPU", "cpu", "bo xu ly", "chip", "processor"),
            new Field("gpu", "GPU", "gpu", "card do hoa", "graphics"),
            new Field("ram", "RAM", "ram", "bo nho ram", "bo nho", "memory"),
            new Field("ssd", "SSD / lưu trữ", "ssd", "o cung", "storage", "luu tru"),
            new Field("display", "Màn hình", "man hinh", "display"),
            new Field("os", "Hệ điều hành", "he dieu hanh", "os"),
            new Field("ports", "Cổng kết nối", "cong ket noi", "cong", "ports"),
            new Field("weight", "Trọng lượng", "trong luong", "can nang", "weight"));
    private static final List<Field> PHONE = List.of(
            new Field("chip", "Chip xử lý", "chip", "bo xu ly", "cpu", "processor"),
            new Field("ram", "RAM", "ram", "bo nho ram", "memory ram"),
            new Field("storage", "Dung lượng lưu trữ", "dung luong luu tru", "bo nho trong", "bo nho", "storage", "rom"),
            new Field("display", "Màn hình", "man hinh", "display"),
            new Field("camera", "Camera", "camera chinh", "camera", "may anh"),
            new Field("battery", "Pin", "pin", "dung luong pin", "thoi luong pin", "battery"),
            new Field("os", "Hệ điều hành", "he dieu hanh", "os"),
            new Field("ports", "Cổng kết nối", "cong ket noi", "cong", "ports"));

    private AiComparisonFacts() {}

    static boolean device(ProductResponse product) {
        return !"other".equals(group(product));
    }

    static String group(ProductResponse product) {
        if (COMPUTERS.contains(product.categoryId())) return "laptop";
        if ("phone".equals(product.categoryId())) return "phone";
        return "other";
    }

    static List<ComparisonRow> rows(List<ProductResponse> products, boolean priceOnly) {
        var fields = priceOnly ? List.<Field>of() : switch (group(products.getFirst())) {
            case "laptop" -> LAPTOP;
            case "phone" -> PHONE;
            default -> List.<Field>of();
        };
        var rows = new java.util.ArrayList<>(fields.stream()
                .map(field -> row(field.key(), field.label(), products, product -> field.value(product.specs()))).toList());
        rows.add(row("price", "Giá (VND)", products, ProductResponse::price));
        rows.add(row("stockQty", "Tồn kho", products, ProductResponse::stockQty));
        return List.copyOf(rows);
    }

    static List<MissingSpecs> missing(List<ProductResponse> products, List<ComparisonRow> rows) {
        return products.stream().map(product -> new MissingSpecs(product.id(), rows.stream()
                .filter(row -> row.values().get(product.id()) == null).map(ComparisonRow::key).toList()))
                .filter(item -> !item.keys().isEmpty()).toList();
    }

    static Long capacityGb(Object raw) {
        if (!(raw instanceof String text)) return null;
        var match = CAPACITY.matcher(text);
        if (!match.matches()) return null;
        long capacity = Long.parseLong(match.group(1));
        return "TB".equalsIgnoreCase(match.group(2)) ? capacity * 1000 : capacity;
    }

    private static ComparisonRow row(String key, String label, List<ProductResponse> products,
                                     java.util.function.Function<ProductResponse, Object> value) {
        var values = new LinkedHashMap<String, Object>();
        products.forEach(product -> values.put(product.id(), value.apply(product)));
        return new ComparisonRow(key, label, values);
    }

    private record Field(String key, String label, String... aliases) {
        private Object value(Map<String, Object> specs) {
            if (specs == null) return null;
            return Arrays.stream(aliases).flatMap(alias -> specs.entrySet().stream()
                            .filter(entry -> alias.equals(AiInputPolicy.normalize(entry.getKey()).strip()))
                            .map(Map.Entry::getValue)).filter(Field::usable).findFirst().orElse(null);
        }

        private static boolean usable(Object value) {
            return value instanceof Number || value instanceof String text
                    && !text.isBlank() && text.length() <= 500 && !AiInputPolicy.blocked(text);
        }
    }
}
