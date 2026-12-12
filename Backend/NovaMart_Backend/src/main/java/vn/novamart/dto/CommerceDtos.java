package vn.novamart.dto;

import java.time.Instant;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class CommerceDtos {
    private CommerceDtos() {}

    public enum PaymentMethod { COD, SIMULATED, SEPAY_TEST }
    public enum OrderStatus { PENDING, CONFIRMED, SHIPPING, COMPLETED, CANCELLED }
    public enum PaymentStatus { PENDING, PAID, FAILED, EXPIRED, REFUNDED }
    public enum SimulationOutcome { SUCCESS, FAILURE }

    public record Item(@NotNull @Positive Long productId, @NotNull @Positive @Max(999) Integer quantity) {}
    public record Quantity(@NotNull @Positive @Max(999) Integer quantity) {}
    public record QuoteInput(@NotEmpty @Size(max = 100) List<@NotNull @Valid Item> items,
                             @Size(max = 64) String voucherCode) {}
    public record OrderInput(
            @NotBlank @Size(min = 2, max = 160) String recipientName,
            @NotBlank @Pattern(regexp = "(?:0|\\+84)[1-9][0-9]{8}") String recipientPhone,
            @NotBlank @Email @Size(max = 254) String recipientEmail,
            @NotBlank @Size(min = 8, max = 500) String shippingAddress,
            @Size(max = 1000) String note,
            @NotEmpty @Size(max = 100) List<@NotNull @Valid Item> items,
            @NotNull PaymentMethod paymentMethod,
            @Size(max = 64) String voucherCode
    ) {}

    public record CartLine(String id, String slug, String name, String sku, String brand, String image,
                           long price, int stockQty, boolean active, int quantity) {}
    public record Cart(List<CartLine> items) {}
    public record OrderLine(String productId, String name, String sku, long unitPrice, int quantity) {}
    public record Quote(List<OrderLine> items, long subtotal, long discount, long shipping, long total,
                        String voucherCode, boolean simulationEnabled) {}

    public record Payment(String id, String provider, long amount, PaymentStatus status, Instant createdAt) {}
    public record OrderSummary(String id, String orderCode, OrderStatus status, String paymentMethod,
                               PaymentStatus paymentStatus, long totalAmount, Instant createdAt) {}
    public record OrderDetails(String id, String orderCode, OrderStatus status, String paymentMethod,
                               PaymentStatus paymentStatus, long subtotal, long discount, long shipping,
                               long totalAmount, String voucherCode, Instant createdAt, String recipientName,
                               String recipientPhone, String recipientEmail, String shippingAddress, String note,
                               List<OrderLine> items, List<Payment> payments, boolean simulationEnabled) {}
    public record OrderPage(List<OrderSummary> content, long totalElements, int number, int size) {}
    public record AdminStats(long totalOrders, long pendingOrders, long completedOrders, long completedRevenue) {}

    public record StatusChange(@NotNull OrderStatus status) {}
    public record PaymentStart(@NotNull @Positive Long orderId, @NotBlank @Pattern(regexp = "SIMULATED") String provider) {}
    public record Simulation(@NotNull SimulationOutcome outcome) {}
}
