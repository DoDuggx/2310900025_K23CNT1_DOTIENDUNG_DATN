package vn.novamart.integration.sepay;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.novamart.exception.ApiException;

@Component
public class SePayWebhook {
    public static final String ACCOUNT = "0000000001";
    private static final int WINDOW_SECONDS = 300;
    private final boolean enabled;
    private final String secret;
    private final ObjectReader json;

    public SePayWebhook(@Value("${novamart.sepay.enabled}") boolean enabled,
                        @Value("${novamart.sepay.webhook-secret}") String secret, ObjectMapper mapper) {
        this.enabled = enabled && !secret.isBlank();
        this.secret = secret;
        this.json = mapper.readerFor(JsonNode.class).with(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
                .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    }

    public boolean enabled() { return enabled; }

    public void requireEnabled() {
        if (!enabled) throw ApiException.notFound("SePay Test Mode chưa được cấu hình.");
    }

    public record Deposit(long id, String code, long amount) {}

    public Deposit verify(String timestamp, String signature, byte[] bytes) {
        requireEnabled();
        long now = Instant.now().getEpochSecond();
        if (timestamp == null || !timestamp.matches("[0-9]{1,12}") || signature == null
                || !signature.matches("sha256=[a-fA-F0-9]{64}")
                || Math.abs(now - Long.parseLong(timestamp)) > WINDOW_SECONDS
                || !MessageDigest.isEqual(hmac(timestamp, bytes), HexFormat.of().parseHex(signature.substring(7)))) {
            throw ApiException.unauthorized("Chữ ký webhook SePay không hợp lệ hoặc đã hết hạn.");
        }

        final JsonNode request;
        try {
            request = json.readValue(bytes);
        } catch (IOException failure) {
            throw ApiException.invalid("webhook", "JSON webhook SePay không hợp lệ.");
        }
        if (request == null || !request.isObject()) {
            throw ApiException.invalid("webhook", "JSON webhook SePay phải là một đối tượng.");
        }
        JsonNode id = request.path("id");
        JsonNode amount = request.path("transferAmount");
        String code = request.path("code").textValue();
        if (!"in".equals(request.path("transferType").textValue())
                || !ACCOUNT.equals(request.path("accountNumber").textValue())
                || !"MBBank".equalsIgnoreCase(request.path("gateway").asText("").replace(" ", ""))
                || code == null || !code.matches("NOVA[0-9]{6,8}")
                || !positiveInteger(id) || !positiveInteger(amount)) {
            throw ApiException.invalid("webhook", "Webhook không khớp dữ liệu chuyển khoản SePay Test Mode.");
        }
        return new Deposit(id.longValue(), code, amount.longValue());
    }

    private static boolean positiveInteger(JsonNode value) {
        return value.isIntegralNumber() && value.canConvertToLong() && value.longValue() > 0;
    }

    private byte[] hmac(String timestamp, byte[] bytes) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            mac.update((timestamp + ".").getBytes(StandardCharsets.US_ASCII));
            return mac.doFinal(bytes);
        } catch (GeneralSecurityException failure) {
            throw new IllegalStateException("HmacSHA256 unavailable", failure);
        }
    }
}
