package vn.novamart.service;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Service;
import vn.novamart.dto.CommerceDtos.Item;
import vn.novamart.dto.CommerceDtos.OrderLine;
import vn.novamart.dto.CommerceDtos.Quote;
import vn.novamart.exception.ApiException;
import vn.novamart.repository.CommerceRepository.ProductRow;

@Service
public class PricingService {
    private static final BigInteger MAX_SAFE_AMOUNT = BigInteger.valueOf(9_007_199_254_740_991L);
    private final Environment environment;

    public PricingService(Environment environment) {
        this.environment = environment;
    }

    public boolean simulationEnabled() {
        return environment.acceptsProfiles(Profiles.of("dev"));
    }

    public Map<Long, Integer> quantities(List<Item> items) {
        Map<Long, Integer> result = new TreeMap<>();
        for (Item item : items) {
            if (result.putIfAbsent(item.productId(), item.quantity()) != null) {
                throw ApiException.invalid("items", "Mỗi sản phẩm chỉ được xuất hiện một lần.");
            }
        }
        return result;
    }

    public String normalizeVoucher(String voucherCode) {
        if (voucherCode == null || voucherCode.isBlank()) return null;
        return voucherCode.strip().toUpperCase(Locale.ROOT);
    }

    public Quote quote(Map<Long, Integer> quantities, Map<Long, ProductRow> products, String voucher) {
        var lines = new ArrayList<OrderLine>();
        BigInteger subtotal = BigInteger.ZERO;
        for (var item : quantities.entrySet()) {
            var product = products.get(item.getKey());
            int quantity = item.getValue();
            checkAvailability(product, quantity);
            subtotal = subtotal.add(BigInteger.valueOf(product.price()).multiply(BigInteger.valueOf(quantity)));
            lines.add(new OrderLine(Long.toString(product.id()), product.name(), product.sku(), product.price(), quantity));
        }
        if (subtotal.compareTo(MAX_SAFE_AMOUNT) > 0) {
            throw ApiException.invalid("items", "Giá trị đơn hàng vượt giới hạn.");
        }
        long amount = subtotal.longValueExact();
        long discount = switch (voucher == null ? "" : voucher) {
            case "" -> 0;
            case "NOVA10" -> Math.min(1_000_000, percentage(amount, 10));
            case "TECH5" -> percentage(amount, 5);
            default -> throw ApiException.invalid("voucherCode", "Mã giảm giá không hợp lệ.");
        };
        long shipping = amount == 0 || amount >= 2_000_000 ? 0 : 30_000;
        return new Quote(lines, amount, discount, shipping, amount - discount + shipping, voucher, simulationEnabled());
    }

    public void checkAvailability(ProductRow product, int quantity) {
        if (product == null || !product.active()) {
            throw ApiException.conflict("items", "Sản phẩm không còn được bán.");
        }
        if (quantity > product.stockQty()) {
            throw ApiException.conflict("items", "Tồn kho hiện tại của " + product.name() + " là " + product.stockQty() + ".");
        }
    }

    private long percentage(long amount, int rate) {
        return BigDecimal.valueOf(amount).multiply(BigDecimal.valueOf(rate))
                .movePointLeft(2).setScale(0, RoundingMode.HALF_UP).longValueExact();
    }
}
