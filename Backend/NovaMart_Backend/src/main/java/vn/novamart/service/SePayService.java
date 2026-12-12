package vn.novamart.service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.novamart.dto.CommerceDtos.OrderStatus;
import vn.novamart.dto.CommerceDtos.PaymentStatus;
import vn.novamart.exception.ApiException;
import vn.novamart.integration.sepay.SePayWebhook;
import vn.novamart.repository.CommerceRepository;
import vn.novamart.repository.CommerceRepository.LockedOrder;
import vn.novamart.repository.CommerceRepository.SePayAttempt;

@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
public class SePayService {
    private static final String PROVIDER = "SEPAY_TEST";
    private static final Duration LIFETIME = Duration.ofMinutes(30);
    private final SecureRandom random = new SecureRandom();
    private final CommerceRepository commerce;
    private final SePayWebhook webhook;

    public SePayService(CommerceRepository commerce, SePayWebhook webhook) {
        this.commerce = commerce;
        this.webhook = webhook;
    }

    public record Instructions(String code, long amount, String bank, String accountNumber, String accountHolder,
                               Instant expiresAt, PaymentStatus status) {}

    public void createAttempt(long orderId, long amount) {
        webhook.requireEnabled();
        if (amount <= 0) throw ApiException.invalid("paymentMethod", "Số tiền chuyển khoản phải lớn hơn 0.");
        for (int attempt = 0; attempt < 16; attempt++) {
            String code = String.format(Locale.ROOT, "NOVA%06d", random.nextInt(1_000_000));
            try {
                commerce.insertPayment(orderId, PROVIDER, code, amount);
                return;
            } catch (DuplicateKeyException collision) {
                // The unique provider/reference index handles concurrent code allocation.
            }
        }
        throw ApiException.conflict("paymentMethod", "Chưa tạo được mã chuyển khoản. Vui lòng thử lại.");
    }

    public Instructions instructions(long orderId, long owner) {
        owned(orderId, owner);
        return display(latest(orderId));
    }

    public Instructions retry(long orderId, long owner) {
        webhook.requireEnabled();
        LockedOrder order = owned(orderId, owner);
        SePayAttempt latest = latest(orderId);
        if (order.status() != OrderStatus.PENDING || latest.status() == PaymentStatus.PAID) {
            throw ApiException.conflict("paymentMethod", "Đơn không còn chờ thanh toán SePay.");
        }
        if (effectiveStatus(latest) == PaymentStatus.PENDING) return display(latest);
        if (latest.status() == PaymentStatus.PENDING) commerce.paymentStatus(latest.id(), PaymentStatus.EXPIRED);
        createAttempt(orderId, order.total());
        return display(latest(orderId));
    }

    public void accept(SePayWebhook.Deposit deposit) {
        SePayAttempt original = commerce.sePayByCode(deposit.code());
        if (original == null) throw ApiException.notFound("Không tìm thấy mã thanh toán SePay.");
        // Checkout, retry and cancellation share this order lock.
        LockedOrder order = commerce.lockOrder(original.orderId());
        SePayAttempt payment = latest(order.id());
        if (!PROVIDER.equals(order.method()) || payment.id() != original.id()
                || deposit.amount() != payment.amount() || payment.amount() != order.total()) {
            throw ApiException.conflict("webhook", "Giao dịch SePay không khớp đơn hoặc số tiền.");
        }
        if (payment.status() == PaymentStatus.PAID && Long.valueOf(deposit.id()).equals(payment.transactionId())) return;
        if (order.status() != OrderStatus.PENDING || effectiveStatus(payment) != PaymentStatus.PENDING) {
            throw ApiException.conflict("webhook", "Đơn hoặc lượt thanh toán SePay đã đóng.");
        }
        try {
            commerce.confirmSePay(payment.id(), deposit.id());
        } catch (DuplicateKeyException conflict) {
            throw ApiException.conflict("webhook", "Mã giao dịch SePay đã được dùng cho đơn khác.");
        }
    }

    private LockedOrder owned(long id, long owner) {
        LockedOrder order = commerce.lockOrder(id);
        if (order.userId() != owner || !PROVIDER.equals(order.method())) throw CommerceRepository.orderNotFound();
        return order;
    }

    private SePayAttempt latest(long orderId) {
        SePayAttempt attempt = commerce.latestSePay(orderId);
        if (attempt == null) throw ApiException.notFound("Không tìm thấy lượt thanh toán SePay.");
        return attempt;
    }

    private static PaymentStatus effectiveStatus(SePayAttempt payment) {
        if (payment.status() == PaymentStatus.PENDING && !Instant.now().isBefore(payment.createdAt().plus(LIFETIME))) {
            return PaymentStatus.EXPIRED;
        }
        return payment.status();
    }

    private static Instructions display(SePayAttempt payment) {
        return new Instructions(payment.code(), payment.amount(), "MB Bank", SePayWebhook.ACCOUNT, "NOVAMART",
                payment.createdAt().plus(LIFETIME), effectiveStatus(payment));
    }
}
