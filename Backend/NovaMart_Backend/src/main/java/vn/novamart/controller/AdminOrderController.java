package vn.novamart.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.*;
import vn.novamart.dto.CommerceDtos.*;
import vn.novamart.service.OrderService;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminOrderController {
    private final OrderService orders;

    public AdminOrderController(OrderService orders) { this.orders = orders; }

    @GetMapping("/orders")
    OrderPage list(@RequestParam(required = false) @Size(max = 40) String keyword,
                   @RequestParam(required = false) OrderStatus status,
                   @RequestParam(defaultValue = "0") @Min(0) int page,
                   @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return orders.list(null, keyword, status, page, size);
    }

    @GetMapping("/orders/{id}")
    OrderDetails details(@PathVariable @Positive long id) { return orders.details(id, null); }

    @PutMapping("/orders/{id}/status")
    OrderDetails update(@PathVariable @Positive long id, @Valid @RequestBody StatusChange input) {
        return orders.adminStatus(id, input.status());
    }

    @GetMapping("/dashboard")
    AdminStats dashboard() { return orders.stats(); }
}
