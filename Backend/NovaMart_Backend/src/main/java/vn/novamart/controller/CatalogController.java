package vn.novamart.controller;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.novamart.dto.CategoryResponse;
import vn.novamart.dto.ProductFilter;
import vn.novamart.dto.ProductPageResponse;
import vn.novamart.dto.ProductResponse;
import vn.novamart.service.CatalogService;

@RestController
@RequestMapping("/api/v1")
public class CatalogController {
    private final CatalogService catalog;

    public CatalogController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/categories")
    public List<CategoryResponse> categories() {
        return catalog.categories();
    }

    @GetMapping("/products")
    public ProductPageResponse products(@Valid @ModelAttribute ProductFilter filter, HttpServletRequest request) {
        return catalog.products(filter, request.getParameterValues("sort"));
    }

    @GetMapping("/products/{id}")
    public ProductResponse productById(@PathVariable @Positive long id) {
        return catalog.productById(id);
    }

    @GetMapping("/products/by-slug/{slug}")
    public ProductResponse productBySlug(@PathVariable String slug) {
        return catalog.productBySlug(slug);
    }
}
