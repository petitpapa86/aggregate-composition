package com.servicecomposer.bounded_contexts.marketing.domain.models;

import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Product details entity for the marketing bounded context.
 * Manages rich product information for display and marketing purposes.
 */
@Data
public class ProductDetails {
    private final ProductId id;
    private final String name;
    private final String description;
    private final String imageUrl;
    private final String category;
    private final String brand;
    private final String shortDescription;
    private final String specifications; // JSON string
    private final String features; // JSON string
    private final boolean isActive;
    private final boolean isFeatured;
    private final int viewCount;
    private final Double rating;
    private final int reviewCount;
    private final String tags;
    private final String metaTitle;
    private final String metaDescription;
    private final String metaKeywords;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public ProductDetails(ProductId id, String name, String description, String imageUrl,
                         String category, String brand, String shortDescription,
                         String specifications, String features, boolean isActive,
                         boolean isFeatured, int viewCount, Double rating, int reviewCount,
                         String tags, String metaTitle, String metaDescription,
                         String metaKeywords, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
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

    public static ProductDetails create(ProductId id, String name, String description) {
        LocalDateTime now = LocalDateTime.now();
        return new ProductDetails(id, name, description, null, null, null, null,
                                null, null, true, false, 0, null, 0, null,
                                null, null, null, now, now);
    }

    public ProductDetails incrementViewCount() {
        return new ProductDetails(id, name, description, imageUrl, category, brand,
                                shortDescription, specifications, features, isActive,
                                isFeatured, viewCount + 1, rating, reviewCount, tags,
                                metaTitle, metaDescription, metaKeywords, createdAt,
                                LocalDateTime.now());
    }

    public ProductDetails updateRating(Double newRating, int newReviewCount) {
        return new ProductDetails(id, name, description, imageUrl, category, brand,
                                shortDescription, specifications, features, isActive,
                                isFeatured, viewCount, newRating, newReviewCount, tags,
                                metaTitle, metaDescription, metaKeywords, createdAt,
                                LocalDateTime.now());
    }

    public boolean isAvailable() {
        return isActive;
    }
}