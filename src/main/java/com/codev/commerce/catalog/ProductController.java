package com.codev.commerce.catalog;

import com.codev.commerce.catalog.dto.CategoryRequest;
import com.codev.commerce.catalog.dto.CategoryResponse;
import com.codev.commerce.catalog.dto.ProductRequest;
import com.codev.commerce.catalog.dto.ProductResponse;
import com.codev.commerce.common.PageResponse;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api")
@Validated
@Api(tags = "Catalog")
public class ProductController {

    private final CatalogService catalogService;

    public ProductController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/products")
    @ApiOperation("List all active catalog products")
    public List<ProductResponse> listProducts(@RequestParam(required = false) String category) {
        if (category != null && !category.isBlank()) {
            return catalogService.findProductsByCategory(category);
        }
        return catalogService.listActiveProducts();
    }

    @GetMapping("/products/page")
    @ApiOperation("List active catalog products with pagination")
    public PageResponse<ProductResponse> listProductsPage(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return catalogService.listActiveProductsPage(page, size);
    }

    @GetMapping("/products/{id}")
    @ApiOperation("Get product by id")
    public ProductResponse getProduct(@PathVariable Long id) {
        return catalogService.getProduct(id);
    }

    @PostMapping("/products")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @ApiOperation("Create a new product")
    public ResponseEntity<ProductResponse> createProduct(@Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogService.createProduct(request));
    }

    @PatchMapping("/products/{id}/price")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @ApiOperation("Update product base price and record history")
    public ProductResponse updatePrice(
            @PathVariable Long id,
            @RequestParam BigDecimal price,
            @RequestParam(defaultValue = "Manual adjustment") String reason) {
        return catalogService.updateProductPrice(id, price, reason);
    }

    @GetMapping("/categories")
    @ApiOperation("List active product categories")
    public List<CategoryResponse> listCategories() {
        return catalogService.listActiveCategories();
    }

    @PostMapping("/categories")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @ApiOperation("Create a new product category")
    public ResponseEntity<CategoryResponse> createCategory(@Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogService.createCategory(request));
    }
}
