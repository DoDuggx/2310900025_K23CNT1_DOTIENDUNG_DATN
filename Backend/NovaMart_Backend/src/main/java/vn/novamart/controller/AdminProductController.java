package vn.novamart.controller;

import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.novamart.dto.ProductResponse;
import vn.novamart.dto.ProductWriteRequest;
import vn.novamart.service.AdminProductService;

@RestController
@RequestMapping("/api/v1/admin/products")
public class AdminProductController {
    private final AdminProductService products;

    public AdminProductController(AdminProductService products) { this.products = products; }

    @GetMapping
    List<ProductResponse> list() { return products.list(); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ProductResponse create(@Valid @RequestBody ProductWriteRequest input) { return products.create(input); }

    @PutMapping("/{id}")
    ProductResponse update(@PathVariable @Positive long id, @Valid @RequestBody ProductWriteRequest input) {
        return products.update(id, input);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deactivate(@PathVariable @Positive long id) { products.deactivate(id); }
}
