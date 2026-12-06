package vn.novamart.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.novamart.dto.CommerceDtos.Cart;
import vn.novamart.dto.CommerceDtos.Quote;
import vn.novamart.dto.CommerceDtos.QuoteInput;
import vn.novamart.exception.ApiException;
import vn.novamart.repository.CommerceRepository;

@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
public class CartService {
    private final CommerceRepository commerce;
    private final PricingService pricing;

    public CartService(CommerceRepository commerce, PricingService pricing) {
        this.commerce = commerce;
        this.pricing = pricing;
    }

    @Transactional(readOnly = true)
    public Cart cart(long userId) {
        return new Cart(commerce.cart(userId));
    }

    public Cart put(long userId, long productId, int quantity, boolean add) {
        commerce.lockAccount(userId);
        var items = commerce.cart(userId);
        var current = items.stream().filter(item -> item.id().equals(Long.toString(productId))).findFirst();
        if (current.isEmpty() && items.size() >= 100) {
            throw ApiException.conflict("items", "Giỏ hàng đã đạt giới hạn 100 sản phẩm.");
        }
        int nextQuantity = add ? quantity + current.map(item -> item.quantity()).orElse(0) : quantity;
        if (nextQuantity > 999) throw ApiException.invalid("quantity", "Số lượng tối đa là 999.");
        var product = commerce.products(List.of(productId), false).get(productId);
        pricing.checkAvailability(product, nextQuantity);
        commerce.saveCartItem(userId, productId, nextQuantity);
        return cart(userId);
    }

    public Cart remove(long userId, long productId) {
        commerce.lockAccount(userId);
        commerce.removeCartItem(userId, productId);
        return cart(userId);
    }

    @Transactional(readOnly = true)
    public Quote quote(QuoteInput input) {
        var quantities = pricing.quantities(input.items());
        return pricing.quote(quantities, commerce.products(quantities.keySet(), false),
                pricing.normalizeVoucher(input.voucherCode()));
    }
}
