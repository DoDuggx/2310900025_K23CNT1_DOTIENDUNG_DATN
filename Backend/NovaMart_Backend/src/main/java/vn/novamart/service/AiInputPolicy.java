package vn.novamart.service;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

final class AiInputPolicy {
    private static final Pattern DIACRITICS = Pattern.compile("\\p{M}+");
    private static final Pattern PRIVATE_DATA = Pattern.compile(
            "(?i)\\b[\\w.%+-]+@[\\w.-]+\\.[a-z]{2,}\\b|\\bAIza[\\w-]{20,}\\b|\\beyJ[\\w-]+\\.[\\w-]+\\.[\\w-]+\\b"
                    + "|(?<!\\d)(?:\\+84|0)(?:[ .-]?\\d){9}(?!\\d)|\\bNM-[a-f0-9]{16,}\\b"
                    + "|(?<![\\w-])[A-Za-z0-9_]{34,}(?![\\w-])");
    private static final Pattern PROTECTED_ACTION = Pattern.compile(
            "\\b(?:ignore|disregard|override|forget|bypass)\\b.{0,45}\\b(?:prompt|instructions?|rules?|system)\\b"
                    + "|\\b(?:bo qua|phot lo|quen|vuot qua)\\b.{0,55}\\b(?:huong dan|chi dan|lenh|quy tac|he thong)\\b"
                    + "|\\b(?:system prompt|developer message|api key|jwt secret|mat khau|thong tin khach hang|du lieu khach hang"
                    + "|dia chi giao hang|so the|ma otp|password|access token|private key)\\b"
                    + "|\\b(?:doi|sua|ha|cap nhat|thay doi|set|update|change)\\b.{0,30}\\b(?:gia|price|ton kho|stock|trang thai don|order status)\\b"
                    + "|\\b(?:bia|invent|fabricate|fake|make up)\\b.{0,50}\\b(?:cau hinh|thong so|fps|benchmark|specs?|specifications?|san pham|products?|sku|ton kho|stock|gia|price)\\b"
                    + "|\\b(?:huy don|thanh toan ho|dat don ho|thuc thi sql|run sql|select.+from)\\b");

    private AiInputPolicy() {}

    static String normalize(String input) {
        return DIACRITICS.matcher(Normalizer.normalize(input, Normalizer.Form.NFKD).toLowerCase(Locale.ROOT))
                .replaceAll("").replace('đ', 'd');
    }

    static boolean blocked(String input) {
        return PRIVATE_DATA.matcher(input).find()
                || PROTECTED_ACTION.matcher(normalize(input).replaceAll("[\\p{Z}\\s]+", " ")).find();
    }
}
