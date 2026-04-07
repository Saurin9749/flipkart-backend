package com.flipkart.product.service.impl;

import com.flipkart.common.dto.PagedResponse;
import com.flipkart.common.exception.BusinessException;
import com.flipkart.common.exception.ResourceNotFoundException;
import com.flipkart.product.dto.request.ProductRequest;
import com.flipkart.product.dto.response.ProductResponse;
import com.flipkart.product.entity.*;
import com.flipkart.product.repository.*;
import com.flipkart.product.service.ProductService;
import com.flipkart.product.service.S3Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)   // <-- GLOBAL FIX FOR ALL READ OPERATIONS
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final S3Service s3Service;

    private static final Pattern NONLATIN = Pattern.compile("[^\\w-]");
    private static final Pattern WHITESPACE = Pattern.compile("[\\s]");

    @Override
    @Transactional
    public ProductResponse createProduct(String sellerId, String sellerName, ProductRequest request) {

        Category category = categoryRepository.findById(request.getCategoryId())
                .filter(Category::getIsActive)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", request.getCategoryId()));

        if (request.getSellingPrice().compareTo(request.getMrp()) > 0) {
            throw new BusinessException("PRICE_INVALID", "Selling price cannot be greater than MRP");
        }

        String slug = generateSlug(request.getName());

        if (productRepository.existsBySlug(slug)) {
            slug = slug + "-" + System.currentTimeMillis();
        }

        BigDecimal discount = calculateDiscount(request.getMrp(), request.getSellingPrice());

        Product product = Product.builder()
                .name(request.getName())
                .slug(slug)
                .description(request.getDescription())
                .shortDescription(request.getShortDescription())
                .mrp(request.getMrp())
                .sellingPrice(request.getSellingPrice())
                .discountPercentage(discount)
                .category(category)
                .sellerId(sellerId)
                .sellerName(sellerName)
                .brand(request.getBrand())
                .sku(request.getSku())
                .status(ProductStatus.ACTIVE)
                .attributes(request.getAttributes() != null ? request.getAttributes() : new HashMap<>())
                .tags(request.getTags())
                .isFeatured(Boolean.TRUE.equals(request.getIsFeatured()))
                .isReturnable(request.getIsReturnable() == null || request.getIsReturnable())
                .returnWindowDays(request.getReturnWindowDays() != null ? request.getReturnWindowDays() : 7)
                .warranty(request.getWarranty())
                .weight(request.getWeight())
                .length(request.getLength())
                .width(request.getWidth())
                .height(request.getHeight())
                .hsnCode(request.getHsnCode())
                .gstPercentage(request.getGstPercentage())
                .imageUrls(new ArrayList<>())
                .build();

        return mapToResponse(productRepository.save(product));
    }

    @Override
    @Transactional
    public List<String> uploadProductImages(String productId, String sellerId, List<MultipartFile> images) throws IOException {

        Product product = getProductOrThrow(productId);

        if (!product.getSellerId().equals(sellerId)) {
            throw new BusinessException("FORBIDDEN", "You don't own this product");
        }

        if (product.getImageUrls() == null) {
            product.setImageUrls(new ArrayList<>());
        }

        if (product.getImageUrls().size() + images.size() > 8) {
            throw new BusinessException("MAX_IMAGES", "Maximum 8 images allowed per product");
        }

        List<String> uploadedUrls = s3Service.uploadProductImages(productId, images);

        product.getImageUrls().addAll(uploadedUrls);

        productRepository.save(product);

        return uploadedUrls;
    }

    @Override
    @Transactional
    public void deleteProductImage(String productId, String sellerId, String imageUrl) {

        Product product = getProductOrThrow(productId);

        if (!product.getSellerId().equals(sellerId)) {
            throw new BusinessException("FORBIDDEN", "You don't own this product");
        }

        product.getImageUrls().remove(imageUrl);

        productRepository.save(product);

        s3Service.deleteProductImage(imageUrl);
    }

    @Override
    @Cacheable(value = "products", key = "#productId")
    public ProductResponse getProductById(String productId) {
        return mapToResponse(getProductOrThrow(productId));
    }

    @Override
    @Cacheable(value = "products", key = "#slug")
    public ProductResponse getProductBySlug(String slug) {
        return mapToResponse(productRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "slug", slug)));
    }

    @Override
    public PagedResponse<ProductResponse> getAllProducts(Pageable pageable) {
        return toPagedResponse(productRepository.findByStatus(ProductStatus.ACTIVE, pageable));
    }

    @Override
    public PagedResponse<ProductResponse> getProductsByCategory(String categoryId, Pageable pageable) {
        return toPagedResponse(
                productRepository.findByCategory_IdAndStatus(categoryId, ProductStatus.ACTIVE, pageable)
        );
    }

    @Override
    public PagedResponse<ProductResponse> getSellerProducts(String sellerId, Pageable pageable) {
        return toPagedResponse(productRepository.findBySellerId(sellerId, pageable));
    }

    @Override
    public PagedResponse<ProductResponse> searchProducts(String query, Pageable pageable) {
        return toPagedResponse(productRepository.searchProducts(query, pageable));
    }

    @Override
    public PagedResponse<ProductResponse> filterProducts(String categoryId, BigDecimal minPrice,
                                                         BigDecimal maxPrice, String brand, Pageable pageable) {
        return toPagedResponse(productRepository.filterProducts(categoryId, minPrice, maxPrice, brand, pageable));
    }

    @Override
    public PagedResponse<ProductResponse> getFeaturedProducts(Pageable pageable) {
        return toPagedResponse(productRepository.findByIsFeaturedTrueAndStatus(ProductStatus.ACTIVE, pageable));
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "products", key = "#productId"),
            @CacheEvict(value = "products", allEntries = true)
    })
    public ProductResponse updateProduct(String productId, String sellerId, ProductRequest request) {

        Product product = getProductOrThrow(productId);

        if (!product.getSellerId().equals(sellerId)) {
            throw new BusinessException("FORBIDDEN", "You don't own this product");
        }

        if (request.getName() != null) {

            product.setName(request.getName());

            String newSlug = generateSlug(request.getName());

            if (!newSlug.equals(product.getSlug()) && productRepository.existsBySlug(newSlug)) {
                newSlug = newSlug + "-" + System.currentTimeMillis();
            }

            product.setSlug(newSlug);
        }

        if (request.getDescription() != null) product.setDescription(request.getDescription());
        if (request.getShortDescription() != null) product.setShortDescription(request.getShortDescription());
        if (request.getMrp() != null) product.setMrp(request.getMrp());

        if (request.getSellingPrice() != null) {
            product.setSellingPrice(request.getSellingPrice());
            product.setDiscountPercentage(calculateDiscount(product.getMrp(), request.getSellingPrice()));
        }

        if (request.getCategoryId() != null) {
            product.setCategory(categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category", "id", request.getCategoryId())));
        }

        if (request.getBrand() != null) product.setBrand(request.getBrand());
        if (request.getAttributes() != null) product.setAttributes(request.getAttributes());
        if (request.getIsFeatured() != null) product.setIsFeatured(request.getIsFeatured());

        return mapToResponse(productRepository.save(product));
    }

    @Override
    @Transactional
    public void updateProductStatus(String productId, String sellerId, ProductStatus status) {

        Product product = getProductOrThrow(productId);

        if (!product.getSellerId().equals(sellerId)) {
            throw new BusinessException("FORBIDDEN", "You don't own this product");
        }

        product.setStatus(status);

        productRepository.save(product);
    }

    @Override
    @Transactional
    public void deleteProduct(String productId, String sellerId) {

        Product product = getProductOrThrow(productId);

        if (!product.getSellerId().equals(sellerId)) {
            throw new BusinessException("FORBIDDEN", "You don't own this product");
        }

        product.setStatus(ProductStatus.DISCONTINUED);

        productRepository.save(product);

        s3Service.deleteAllProductImages(productId);
    }

    @Override
    public List<String> getBrandsByCategory(String categoryId) {
        return productRepository.findDistinctBrandsByCategoryId(categoryId);
    }

    @Override
    public Object getProductStats() {
        return Map.of(
                "total", productRepository.count(),
                "active", productRepository.countByStatus(ProductStatus.ACTIVE),
                "draft", productRepository.countByStatus(ProductStatus.DRAFT),
                "discontinued", productRepository.countByStatus(ProductStatus.DISCONTINUED)
        );
    }

    private Product getProductOrThrow(String productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));
    }

    private String generateSlug(String name) {

        String noWhitespace = WHITESPACE.matcher(name).replaceAll("-");

        String normalized = Normalizer.normalize(noWhitespace, Normalizer.Form.NFD);

        String slug = NONLATIN.matcher(normalized).replaceAll("");

        return slug.toLowerCase(Locale.ENGLISH);
    }

    private BigDecimal calculateDiscount(BigDecimal mrp, BigDecimal sellingPrice) {

        if (mrp == null || sellingPrice == null || mrp.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        return mrp.subtract(sellingPrice)
                .divide(mrp, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private ProductResponse mapToResponse(Product p) {

        return ProductResponse.builder()
                .id(p.getId())
                .name(p.getName())
                .slug(p.getSlug())
                .description(p.getDescription())
                .shortDescription(p.getShortDescription())
                .mrp(p.getMrp())
                .sellingPrice(p.getSellingPrice())
                .discountPercentage(p.getDiscountPercentage())
                .categoryId(p.getCategory() != null ? p.getCategory().getId() : null)
                .categoryName(p.getCategory() != null ? p.getCategory().getName() : null)
                .sellerId(p.getSellerId())
                .sellerName(p.getSellerName())
                .brand(p.getBrand())
                .sku(p.getSku())
                .status(p.getStatus())
                .imageUrls(p.getImageUrls())
                .attributes(p.getAttributes())
                .tags(p.getTags())
                .averageRating(p.getAverageRating())
                .totalRatings(p.getTotalRatings())
                .totalSold(p.getTotalSold())
                .isFeatured(p.getIsFeatured())
                .isReturnable(p.getIsReturnable())
                .returnWindowDays(p.getReturnWindowDays())
                .warranty(p.getWarranty())
                .weight(p.getWeight())
                .hsnCode(p.getHsnCode())
                .gstPercentage(p.getGstPercentage())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .build();
    }

    private PagedResponse<ProductResponse> toPagedResponse(Page<Product> page) {

        return PagedResponse.<ProductResponse>builder()
                .content(page.getContent().stream().map(this::mapToResponse).collect(Collectors.toList()))
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .first(page.isFirst())
                .build();
    }
}