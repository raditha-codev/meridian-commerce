package com.codev.commerce;

import com.codev.commerce.catalog.CatalogService;
import com.codev.commerce.catalog.PriceHistory;
import com.codev.commerce.catalog.dto.CategoryRequest;
import com.codev.commerce.catalog.dto.CategoryResponse;
import com.codev.commerce.catalog.dto.ProductRequest;
import com.codev.commerce.catalog.dto.ProductResponse;
import com.codev.commerce.common.BusinessRuleException;
import com.codev.commerce.common.PageResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CatalogIntegrationTest {

    @Autowired
    private CatalogService catalogService;

    @Test
    void createsAndListsActiveCategories() {
        CategoryRequest req = new CategoryRequest();
        req.setCode("BOOKS");
        req.setName("Books");
        req.setDescription("Technical and fiction books");

        CategoryResponse created = catalogService.createCategory(req);
        assertThat(created.getId()).isNotNull();
        assertThat(catalogService.listActiveCategories())
                .extracting(CategoryResponse::getCode)
                .contains("BOOKS");
    }

    @Test
    void rejectsDuplicateCategoryCode() {
        CategoryRequest req = new CategoryRequest();
        req.setCode("DUP-CAT");
        req.setName("Duplicate");
        catalogService.createCategory(req);

        assertThatThrownBy(() -> catalogService.createCategory(req))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("DUP-CAT");
    }

    @Test
    void createsProductAssignedToCategoryAndFiltersByCategory() {
        CategoryRequest cat = new CategoryRequest();
        cat.setCode("AUDIO");
        cat.setName("Audio");
        catalogService.createCategory(cat);

        ProductRequest prod = new ProductRequest();
        prod.setSku("AUD-001");
        prod.setName("Studio Headphones");
        prod.setBasePrice(new BigDecimal("249.00"));
        prod.setWeightKg(new BigDecimal("0.45"));
        prod.setCategoryCode("AUDIO");

        ProductResponse saved = catalogService.createProduct(prod);
        assertThat(saved.getCategoryCode()).isEqualTo("AUDIO");

        List<ProductResponse> filtered = catalogService.findProductsByCategory("AUDIO");
        assertThat(filtered).hasSize(1);
        assertThat(filtered.get(0).getSku()).isEqualTo("AUD-001");
    }

    @Test
    void rejectsDuplicateProductSku() {
        ProductRequest prod = new ProductRequest();
        prod.setSku("SKU-DUP");
        prod.setName("Widget");
        prod.setBasePrice(new BigDecimal("19.99"));
        catalogService.createProduct(prod);

        assertThatThrownBy(() -> catalogService.createProduct(prod))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("SKU-DUP");
    }

    @Test
    void updatingPriceRecordsPriceHistory() {
        ProductRequest prod = new ProductRequest();
        prod.setSku("PRICE-HIST-1");
        prod.setName("Mechanical Keyboard");
        prod.setBasePrice(new BigDecimal("120.00"));
        ProductResponse saved = catalogService.createProduct(prod);

        ProductResponse updated = catalogService.updateProductPrice(
                saved.getId(), new BigDecimal("135.00"), "Supplier cost increase");

        assertThat(updated.getBasePrice()).isEqualByComparingTo("135.00");
        List<PriceHistory> history = catalogService.getPriceHistory(saved.getId());
        assertThat(history).hasSize(1);
        assertThat(history.get(0).getOldPrice()).isEqualByComparingTo("120.00");
        assertThat(history.get(0).getNewPrice()).isEqualByComparingTo("135.00");
    }

    @Test
    void rejectsNonPositivePriceUpdate() {
        ProductRequest prod = new ProductRequest();
        prod.setSku("PRICE-ZERO-1");
        prod.setName("Mouse");
        prod.setBasePrice(new BigDecimal("40.00"));
        ProductResponse saved = catalogService.createProduct(prod);

        assertThatThrownBy(() -> catalogService.updateProductPrice(saved.getId(), BigDecimal.ZERO, "Invalid"))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void listsActiveProducts() {
        ProductRequest prod = new ProductRequest();
        prod.setSku("LIST-001");
        prod.setName("USB-C Hub");
        prod.setBasePrice(new BigDecimal("49.50"));
        catalogService.createProduct(prod);

        assertThat(catalogService.listActiveProducts())
                .extracting(ProductResponse::getSku)
                .contains("LIST-001");
    }

    @Test
    void paginatesActiveProductsWithPageResponse() {
        for (int i = 1; i <= 3; i++) {
            ProductRequest prod = new ProductRequest();
            prod.setSku("PAGE-00" + i);
            prod.setName("Paged Item " + i);
            prod.setBasePrice(new BigDecimal("10.00").multiply(BigDecimal.valueOf(i)));
            catalogService.createProduct(prod);
        }

        PageResponse<ProductResponse> firstPage = catalogService.listActiveProductsPage(0, 2);
        assertThat(firstPage.getPage()).isEqualTo(0);
        assertThat(firstPage.getSize()).isEqualTo(2);
        assertThat(firstPage.getContent()).hasSize(2);
        assertThat(firstPage.getTotalElements()).isGreaterThanOrEqualTo(3);
        assertThat(firstPage.getTotalPages()).isGreaterThanOrEqualTo(2);
    }
}
