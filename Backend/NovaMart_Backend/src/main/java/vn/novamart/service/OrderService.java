package vn.novamart.service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.UUID;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.novamart.dto.CommerceDtos.*;
import vn.novamart.exception.ApiException;
import vn.novamart.repository.CommerceRepository;
import vn.novamart.repository.CommerceRepository.LockedOrder;

@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
public class OrderService {
    private final CommerceRepository commerce;
    private final PricingService pricing;
    private final ObjectMapper json;
    private final SePayService sePay;

    public OrderService(CommerceRepository commerce, PricingService pricing, ObjectMapper json, SePayService sePay) {
        this.commerce = commerce;
        this.pricing = pricing;
        this.json = json;
        this.sePay = sePay;
    }

    public OrderDetails create(long userId, String key, OrderInput input) {
        var quantities = pricing.quantities(input.items());
        var voucher = pricing.normalizeVoucher(input.voucherCode());
        String recipient = input.recipientName().strip();
        String address = input.shippingAddress().strip();
        if (recipient.length() < 2) throw ApiException.invalid("recipientName", "Nhập tên người nhận có ít nhất 2 ký tự.");
        if (address.length() < 8) throw ApiException.invalid("shippingAddress", "Nhập địa chỉ giao hàng cụ thể.");

        var order = new LinkedHashMap<String, Object>();
        order.put("recipient_name", recipient);
        order.put("recipient_phone", input.recipientPhone());
        order.put("recipient_email", input.recipientEmail().strip().toLowerCase(Locale.ROOT));
        order.put("shipping_address", address);
        order.put("note", input.note() == null ? "" : input.note().strip());
        order.put("voucher_code", voucher);
        order.put("payment_method", input.paymentMethod().name());
        var fingerprint = new LinkedHashMap<>(order);
        fingerprint.put("items", quantities);
        String hash = requestHash(fingerprint);

        // The account row serializes cart writes and retries of an order by the same user.
        commerce.lockAccount(userId);
        var existing = commerce.existing(userId, key);
        if (existing != null) {
            if (!existing.requestHash().equals(hash)) {
                throw ApiException.conflict("idempotencyKey", "Mã gửi lại đã được dùng cho nội dung đơn khác.");
            }
            return details(existing.id(), userId);
        }
        if (input.paymentMethod() == PaymentMethod.SIMULATED) requireSimulation();

        var quote = pricing.quote(quantities, commerce.products(quantities.keySet(), true), voucher);
        order.put("user_id", userId);
        order.put("order_code", "NM-" + UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT));
        order.put("idempotency_key", key);
        order.put("request_hash", hash);
        order.put("subtotal", quote.subtotal());
        order.put("discount_amount", quote.discount());
        order.put("shipping_fee", quote.shipping());
        order.put("total_amount", quote.total());
        long id = commerce.insertOrder(order);
        for (OrderLine line : quote.items()) {
            long productId = Long.parseLong(line.productId());
            commerce.stock(productId, -line.quantity());
            commerce.insertLine(id, line);
            commerce.consumeCart(userId, productId, line.quantity());
        }
        if (input.paymentMethod() == PaymentMethod.COD) {
            commerce.insertPayment(id, "COD", UUID.randomUUID().toString(), quote.total());
        } else if (input.paymentMethod() == PaymentMethod.SEPAY_TEST) {
            sePay.createAttempt(id, quote.total());
        }
        return details(id, userId);
    }

    @Transactional(readOnly = true)
    public OrderDetails details(long id, Long owner) {
        return commerce.details(id, owner, pricing.simulationEnabled());
    }

    @Transactional(readOnly = true)
    public OrderPage list(Long owner, String keyword, OrderStatus status, int page, int size) {
        return commerce.orders(owner, keyword == null || keyword.isBlank() ? null : keyword.strip(), status, page, size);
    }

    @Transactional(readOnly = true)
    public AdminStats stats() {
        return commerce.stats();
    }

    public OrderDetails cancel(long id, long owner) {
        var order = owned(id, owner);
        if (order.status() == OrderStatus.CANCELLED) return details(id, owner);
        if (order.status() != OrderStatus.PENDING) {
            throw ApiException.conflict("status", "Khách hàng chỉ có thể hủy đơn đang chờ xác nhận.");
        }
        return transition(order, OrderStatus.CANCELLED, owner);
    }

    public OrderDetails adminStatus(long id, OrderStatus target) {
        return transition(commerce.lockOrder(id), target, null);
    }

    public Payment startPayment(long orderId, long owner) {
        requireSimulation();
        var order = owned(orderId, owner);
        var latest = latestPayment(order.id());
        if (!"SIMULATED".equals(order.method()) || order.status() != OrderStatus.PENDING) {
            throw ApiException.conflict("paymentMethod", "Đơn này không còn chờ thanh toán mô phỏng.");
        }
        if (latest != null && (latest.status() == PaymentStatus.PENDING || latest.status() == PaymentStatus.PAID)) {
            return latest;
        }
        commerce.insertPayment(orderId, "SIMULATED", UUID.randomUUID().toString(), order.total());
        return latestPayment(orderId);
    }

    public OrderDetails simulate(long paymentId, long owner, SimulationOutcome outcome) {
        requireSimulation();
        var order = owned(commerce.paymentOrderId(paymentId), owner);
        var payment = commerce.payments(order.id()).stream().filter(row -> row.id().equals(Long.toString(paymentId)))
                .findFirst().orElseThrow(() -> ApiException.notFound("Không tìm thấy giao dịch."));
        if (!"SIMULATED".equals(payment.provider())) {
            throw ApiException.conflict("paymentMethod", "Giao dịch này không hỗ trợ mô phỏng.");
        }
        PaymentStatus target = outcome == SimulationOutcome.SUCCESS ? PaymentStatus.PAID : PaymentStatus.FAILED;
        if (payment.status() == target) return details(order.id(), owner);
        if (payment.status() != PaymentStatus.PENDING || order.status() != OrderStatus.PENDING) {
            throw ApiException.conflict("status", "Giao dịch đã có kết quả hoặc đơn đã được xử lý.");
        }
        commerce.paymentStatus(paymentId, target);
        return details(order.id(), owner);
    }

    private OrderDetails transition(LockedOrder order, OrderStatus target, Long owner) {
        if (order.status() == target) return details(order.id(), owner);
        boolean allowed = switch (order.status()) {
            case PENDING -> target == OrderStatus.CONFIRMED || target == OrderStatus.CANCELLED;
            case CONFIRMED -> target == OrderStatus.SHIPPING || target == OrderStatus.CANCELLED;
            case SHIPPING -> target == OrderStatus.COMPLETED;
            case COMPLETED, CANCELLED -> false;
        };
        if (!allowed) throw ApiException.conflict("status", "Không thể chuyển sang trạng thái này.");
        Payment payment = latestPayment(order.id());
        if (target == OrderStatus.CONFIRMED && !"COD".equals(order.method())
                && (payment == null || payment.status() != PaymentStatus.PAID)) {
            throw ApiException.conflict("status", "Đơn trực tuyến cần thanh toán thành công trước khi xác nhận.");
        }
        if (target == OrderStatus.CANCELLED) {
            if (payment != null && payment.status() == PaymentStatus.PAID && "SEPAY_TEST".equals(payment.provider())) {
                throw ApiException.conflict("status", "Đơn SePay đã thanh toán, cần đối soát trước khi hủy.");
            }
            restoreStock(order.id());
            if (payment != null && payment.status() == PaymentStatus.PENDING) {
                commerce.paymentStatus(Long.parseLong(payment.id()), PaymentStatus.EXPIRED);
            } else if (payment != null && payment.status() == PaymentStatus.PAID && "SIMULATED".equals(payment.provider())) {
                commerce.paymentStatus(Long.parseLong(payment.id()), PaymentStatus.REFUNDED);
            }
        }
        if (target == OrderStatus.COMPLETED && "COD".equals(order.method()) && payment != null) {
            commerce.paymentStatus(Long.parseLong(payment.id()), PaymentStatus.PAID);
        }
        commerce.orderStatus(order.id(), target);
        return details(order.id(), owner);
    }

    private void restoreStock(long orderId) {
        var lines = commerce.orderLines(orderId);
        var ids = lines.stream().map(line -> Long.valueOf(line.productId())).toList();
        var products = commerce.products(ids, true);
        for (OrderLine line : lines) {
            long id = Long.parseLong(line.productId());
            if ((long) products.get(id).stockQty() + line.quantity() > Integer.MAX_VALUE) {
                throw ApiException.conflict("items", "Tồn kho sẽ vượt giới hạn. Hãy kiểm tra số lượng trong kho.");
            }
            commerce.stock(id, line.quantity());
        }
    }

    private Payment latestPayment(long orderId) {
        return commerce.payments(orderId).stream().findFirst().orElse(null);
    }

    private LockedOrder owned(long id, long owner) {
        var order = commerce.lockOrder(id);
        if (order.userId() != owner) throw CommerceRepository.orderNotFound();
        return order;
    }

    private void requireSimulation() {
        if (!pricing.simulationEnabled()) throw ApiException.notFound("Thanh toán mô phỏng chỉ khả dụng trong profile dev.");
    }

    private String requestHash(Object payload) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(json.writeValueAsBytes(payload)));
        } catch (NoSuchAlgorithmException | JsonProcessingException ex) {
            throw new IllegalStateException("Unable to fingerprint order request", ex);
        }
    }
}
