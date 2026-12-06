package vn.novamart.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import vn.novamart.dto.CommerceDtos.*;
import vn.novamart.service.CartService;
import vn.novamart.service.OrderService;

@RestController
@RequestMapping("/api/v1")
public class CommerceController {
    private final CartService cart;
    private final OrderService orders;

    public CommerceController(CartService cart, OrderService orders) {
        this.cart = cart;
        this.orders = orders;
    }

    @GetMapping("/cart")
    Cart cart(@AuthenticationPrincipal Jwt jwt) { return cart.cart(user(jwt)); }

    @PostMapping("/cart/items")
    Cart add(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Item input) {
        return cart.put(user(jwt), input.productId(), input.quantity(), true);
    }

    @PutMapping("/cart/items/{id}")
    Cart update(@AuthenticationPrincipal Jwt jwt, @PathVariable @Positive long id, @Valid @RequestBody Quantity input) {
        return cart.put(user(jwt), id, input.quantity(), false);
    }

    @DeleteMapping("/cart/items/{id}")
    Cart remove(@AuthenticationPrincipal Jwt jwt, @PathVariable @Positive long id) { return cart.remove(user(jwt), id); }

    @PostMapping("/checkout/quote")
    Quote quote(@Valid @RequestBody QuoteInput input) { return cart.quote(input); }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    OrderDetails create(@AuthenticationPrincipal Jwt jwt,
                        @RequestHeader("Idempotency-Key") @Pattern(regexp = "[A-Za-z0-9_-]{8,128}") String key,
                        @Valid @RequestBody OrderInput input) {
        return orders.create(user(jwt), key, input);
    }

    @GetMapping("/orders")
    OrderPage orders(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "0") @Min(0) int page,
                     @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return orders.list(user(jwt), null, null, page, size);
    }

    @GetMapping("/orders/{id}")
    OrderDetails details(@AuthenticationPrincipal Jwt jwt, @PathVariable @Positive long id) {
        return orders.details(id, user(jwt));
    }

    @PostMapping("/orders/{id}/cancel")
    OrderDetails cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable @Positive long id) { return orders.cancel(id, user(jwt)); }

    @PostMapping("/payments/initiate")
    Payment start(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PaymentStart input) {
        return orders.startPayment(input.orderId(), user(jwt));
    }

    @PostMapping("/payments/{id}/simulate")
    OrderDetails simulate(@AuthenticationPrincipal Jwt jwt, @PathVariable @Positive long id, @Valid @RequestBody Simulation input) {
        return orders.simulate(id, user(jwt), input.outcome());
    }

    private long user(Jwt jwt) { return Long.parseLong(jwt.getSubject()); }
}
