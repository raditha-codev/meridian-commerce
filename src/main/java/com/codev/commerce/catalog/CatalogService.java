package com.codev.commerce.catalog;

import com.codev.commerce.catalog.dto.CategoryRequest;
import com.codev.commerce.catalog.dto.CategoryResponse;
import com.codev.commerce.catalog.dto.ProductRequest;
import com.codev.commerce.catalog.dto.ProductResponse;
import com.codev.commerce.common.BusinessRuleException;
import com.codev.commerce.common.PageResponse;
import com.codev.commerce.common.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CatalogService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final PriceHistoryRepository priceHistoryRepository;

    public CatalogService(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            PriceHistoryRepository priceHistoryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.priceHistoryRepository = priceHistoryRepository;
    }

    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        if (categoryRepository.findByCode(request.getCode()).isPresent()) {
            throw new BusinessRuleException("Category already exists with code: " + request.getCode());
        }
        Category category = new Category();
        category.setCode(request.getCode());
        category.setName(request.getName());
        category.setDescription(request.getDescription());
        category.setActive(true);
        return toCategoryResponse(categoryRepository.save(category));
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listActiveCategories() {
        return categoryRepository.findByActiveTrue().stream()
                .map(this::toCategoryResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        if (productRepository.findBySku(request.getSku()).isPresent()) {
            throw new BusinessRuleException("Product already exists with SKU: " + request.getSku());
        }
        Product product = new Product();
        product.setSku(request.getSku());
        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setBasePrice(request.getBasePrice());
        product.setWeightKg(request.getWeightKg() == null ? BigDecimal.ONE : request.getWeightKg());
        product.setActive(true);
        if (request.getCategoryCode() != null && !request.getCategoryCode().isBlank()) {
            Category category = categoryRepository.findByCode(request.getCategoryCode())
                    .orElseThrow(() -> new ResourceNotFoundException("Category", request.getCategoryCode()));
            product.setCategory(category);
        }
        return toProductResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse updateProductPrice(Long productId, BigDecimal newPrice, String reason) {
        if (newPrice == null || newPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Product price must be positive");
        }
        Product product = getProductEntity(productId);
        BigDecimal oldPrice = product.getBasePrice();
        if (oldPrice.compareTo(newPrice) != 0) {
            PriceHistory history = new PriceHistory();
            history.setProduct(product);
            history.setOldPrice(oldPrice);
            history.setNewPrice(newPrice);
            history.setReason(reason);
            history.setChangedAt(LocalDateTime.now());
            priceHistoryRepository.save(history);

            product.setBasePrice(newPrice);
            product = productRepository.save(product);
        }
        return toProductResponse(product);
    }

    @Transactional(readOnly = true)
    public Product getProductEntity(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", productId));
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(Long productId) {
        return toProductResponse(getProductEntity(productId));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> listActiveProducts() {
        return productRepository.findByActiveTrue().stream()
                .map(this::toProductResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> listActiveProductsPage(int page, int size) {
        Page<Product> result = productRepository.findByActiveTrue(
                PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id")));
        List<ProductResponse> content = result.getContent().stream()
                .map(this::toProductResponse)
                .collect(Collectors.toList());
        return new PageResponse<>(
                content,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findProductsByCategory(String categoryCode) {
        return productRepository.findByCategoryCodeAndActiveTrue(categoryCode).stream()
                .map(this::toProductResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<PriceHistory> getPriceHistory(Long productId) {
        return priceHistoryRepository.findByProductIdOrderByChangedAtDesc(productId);
    }

    private CategoryResponse toCategoryResponse(Category c) {
        return new CategoryResponse(c.getId(), c.getCode(), c.getName(), c.getDescription(), c.isActive());
    }

    private ProductResponse toProductResponse(Product p) {
        String catCode = p.getCategory() != null ? p.getCategory().getCode() : null;
        return new ProductResponse(p.getId(), p.getSku(), p.getName(), p.getDescription(),
                p.getBasePrice(), p.getWeightKg(), p.isActive(), catCode);
    }
}
