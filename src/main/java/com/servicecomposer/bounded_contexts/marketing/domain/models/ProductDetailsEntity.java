package com.servicecomposer.bounded_contexts.marketing.domain.models;

import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * JPA entity for storing product details.
 */
@Entity
@Table(name = "product_details")
@Data
@NoArgsConstructor
public class ProductDetailsEntity {
    @Id
    @Column(name = "product_id", nullable = false)
    private String productId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description")
    private String description;

    @Column(name = "image_url")
    private String imageUrl;

    @Column(name = "category")
    private String category;

    @Column(name = "brand")
    private String brand;

    @Column(name = "short_description")
    private String shortDescription;

    @Column(name = "specifications")
    private String specifications;

    @Column(name = "features")
    private String features;

    @Column(name = "is_active", nullable = false)
    private boolean isActive;

    @Column(name = "is_featured", nullable = false)
    private boolean isFeatured;

    @Column(name = "view_count", nullable = false)
    private int viewCount;

    @Column(name = "rating")
    private Double rating;

    @Column(name = "review_count", nullable = false)
    private int reviewCount;

    @Column(name = "tags")
    private String tags;

    @Column(name = "meta_title")
    private String metaTitle;

    @Column(name = "meta_description")
    private String metaDescription;

    @Column(name = "meta_keywords")
    private String metaKeywords;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public ProductDetailsEntity(String productId, String name, String description, String imageUrl,
                               String category, String brand, String shortDescription,
                               String specifications, String features, boolean isActive,
                               boolean isFeatured, int viewCount, Double rating, int reviewCount,
                               String tags, String metaTitle, String metaDescription,
                               String metaKeywords, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.productId = productId;
        this.name = name;
        this.description = description;
        this.imageUrl = imageUrl;
        this.category = category;
        this.brand = brand;
        this.shortDescription = shortDescription;
        this.specifications = specifications;
        this.features = features;
        this.isActive = isActive;
        this.isFeatured = isFeatured;
        this.viewCount = viewCount;
        this.rating = rating;
        this.reviewCount = reviewCount;
        this.tags = tags;
        this.metaTitle = metaTitle;
        this.metaDescription = metaDescription;
        this.metaKeywords = metaKeywords;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static ProductDetailsEntity create(ProductId productId, String name, String description) {
        LocalDateTime now = LocalDateTime.now();
        return new ProductDetailsEntity(productId.getValue().toString(), name, description, null,
                                      null, null, null, null, null, true, false, 0, null, 0,
                                      null, null, null, null, now, now);
    }

    public ProductDetails toDomain() {
        return new ProductDetails(
            ProductId.of(Long.valueOf(productId)), name, description, imageUrl, category, brand,
            shortDescription, specifications, features, isActive, isFeatured, viewCount,
            rating, reviewCount, tags, metaTitle, metaDescription, metaKeywords,
            createdAt, updatedAt
        );
    }

    public static ProductDetailsEntity fromDomain(ProductDetails productDetails) {
        return new ProductDetailsEntity(
            productDetails.getId().getValue().toString(),
            productDetails.getName(),
            productDetails.getDescription(),
            productDetails.getImageUrl(),
            productDetails.getCategory(),
            productDetails.getBrand(),
            productDetails.getShortDescription(),
            productDetails.getSpecifications(),
            productDetails.getFeatures(),
            productDetails.isActive(),
            productDetails.isFeatured(),
            productDetails.getViewCount(),
            productDetails.getRating(),
            productDetails.getReviewCount(),
            productDetails.getTags(),
            productDetails.getMetaTitle(),
            productDetails.getMetaDescription(),
            productDetails.getMetaKeywords(),
            productDetails.getCreatedAt(),
            productDetails.getUpdatedAt()
        );
    }
}