package vn.novamart.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Positive;
import java.io.IOException;
import java.util.Collections;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import vn.novamart.exception.ApiException;
import vn.novamart.integration.sepay.SePayWebhook;
import vn.novamart.service.SePayService;

@RestController
@RequestMapping("/api/v1")
public class SePayController {
    private static final int MAX_WEBHOOK_BYTES = 16_384;
    private final SePayWebhook webhook;
    private final SePayService payments;

    public SePayController(SePayWebhook webhook, SePayService payments) {
        this.webhook = webhook;
        this.payments = payments;
    }

    @GetMapping("/payments/sepay/options")
    Map<String, Boolean> options() { return Map.of("enabled", webhook.enabled()); }

    @GetMapping("/orders/{id}/sepay")
    ResponseEntity<SePayService.Instructions> instructions(@PathVariable @Positive long id, @AuthenticationPrincipal Jwt user) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(payments.instructions(id, Long.parseLong(user.getSubject())));
    }

    @PostMapping("/orders/{id}/sepay/retry")
    ResponseEntity<SePayService.Instructions> retry(@PathVariable @Positive long id, @AuthenticationPrincipal Jwt user) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(payments.retry(id, Long.parseLong(user.getSubject())));
    }

    @PostMapping(path = "/payments/sepay/webhook", consumes = MediaType.APPLICATION_JSON_VALUE)
    Map<String, Boolean> webhook(HttpServletRequest request) throws IOException {
        webhook.requireEnabled();
        byte[] body = request.getInputStream().readNBytes(MAX_WEBHOOK_BYTES + 1);
        if (body.length > MAX_WEBHOOK_BYTES) throw ApiException.invalid("webhook", "Webhook vượt giới hạn dung lượng.");
        var deposit = webhook.verify(single(request, "X-SePay-Timestamp"), single(request, "X-SePay-Signature"), body);
        payments.accept(deposit);
        return Map.of("success", true);
    }

    private static String single(HttpServletRequest request, String name) {
        var values = Collections.list(request.getHeaders(name));
        return values.size() == 1 ? values.getFirst() : null;
    }
}
