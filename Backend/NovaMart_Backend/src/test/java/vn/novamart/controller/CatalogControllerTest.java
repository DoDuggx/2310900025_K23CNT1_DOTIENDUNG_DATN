package vn.novamart.controller;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import vn.novamart.config.CorsConfig;
import vn.novamart.dto.CategoryResponse;
import vn.novamart.dto.ProductFilter;
import vn.novamart.dto.ProductPageResponse;
import vn.novamart.exception.ApiException;
import vn.novamart.security.SecurityConfig;
import vn.novamart.service.CatalogService;

import static org.mockito.AdditionalMatchers.aryEq;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CatalogController.class)
@Import({CorsConfig.class, SecurityConfig.class})
@TestPropertySource(properties = "novamart.frontend-origin=http://localhost:5173")
class CatalogControllerTest {
    private static final String ORIGIN = "http://localhost:5173";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CatalogService catalog;

    @MockitoBean
    private vn.novamart.security.AccountJwtAuthentication authentication;

    @MockitoBean
    private org.springframework.security.oauth2.jwt.JwtDecoder jwtDecoder;

    @Test
    void exposesCategoriesWithoutAuthentication() throws Exception {
        when(catalog.categories()).thenReturn(List.of(new CategoryResponse("laptop", "Laptop", null, 2)));

        mvc.perform(get("/api/v1/categories").header(HttpHeaders.ORIGIN, ORIGIN))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ORIGIN))
                .andExpect(jsonPath("$[0].id").value("laptop"))
                .andExpect(jsonPath("$[0].count").value(2));
    }

    @Test
    void bindsFiltersAndRepeatedSortParametersWithoutSplittingSortValues() throws Exception {
        var filter = new ProductFilter("pro", "laptop", "Apple", 500L, 1000L, 1, 2);
        when(catalog.products(eq(filter), aryEq(new String[]{"price,desc", "id,asc"})))
                .thenReturn(new ProductPageResponse(List.of(), 2, 1, 1, 2));

        mvc.perform(get("/api/v1/products").param("keyword", "pro").param("categoryId", "laptop")
                        .param("brand", "Apple").param("minPrice", "500").param("maxPrice", "1000")
                        .param("page", "1").param("size", "2").param("sort", "price,desc", "id,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.number").value(1))
                .andExpect(jsonPath("$.size").value(2));
    }

    @Test
    void rejectsInvalidPagination() throws Exception {
        mvc.perform(get("/api/v1/products").param("page", "-1").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.page").exists())
                .andExpect(jsonPath("$.fieldErrors.size").exists());
    }

    @Test
    void returnsNotFoundForUnknownProducts() throws Exception {
        when(catalog.productById(99)).thenThrow(ApiException.productNotFound());
        when(catalog.productBySlug("missing")).thenThrow(ApiException.productNotFound());

        mvc.perform(get("/api/v1/products/99")).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/products/by-slug/missing")).andExpect(status().isNotFound());
    }

    @Test
    void allowsPreflightOnlyFromConfiguredOrigin() throws Exception {
        mvc.perform(options("/api/v1/products").header(HttpHeaders.ORIGIN, ORIGIN)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ORIGIN));

        mvc.perform(options("/api/v1/products").header(HttpHeaders.ORIGIN, "http://localhost:5174")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden());
    }

    @Test
    void deniesAccessToAdminRoutes() throws Exception {
        mvc.perform(get("/api/v1/admin/products")).andExpect(status().isUnauthorized());
    }
}
