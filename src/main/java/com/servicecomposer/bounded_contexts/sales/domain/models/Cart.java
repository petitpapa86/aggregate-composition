package com.servicecomposer.bounded_contexts.sales.domain.models;

import com.servicecomposer.shared.kernel.Money;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Shopping cart entity for the sales bounded context.
 * Manages cart items and calculates totals.
 */
@Data
public class Cart {
    private final CartId id;
    private final List<CartItem> items;
    private final Money totalAmount;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public Cart(CartId id, List<CartItem> items, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.items = items != null ? new ArrayList<>(items) : new ArrayList<>();
        this.totalAmount = calculateTotal();
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static Cart create(CartId id) {
        LocalDateTime now = LocalDateTime.now();
        return new Cart(id, new ArrayList<>(), now, now);
    }

    public Cart addItem(CartItem item) {
        List<CartItem> newItems = new ArrayList<>(items);
        newItems.add(item);
        return new Cart(id, newItems, createdAt, LocalDateTime.now());
    }

    public Cart removeItem(CartItemId itemId) {
        List<CartItem> newItems = items.stream()
                .filter(item -> !itemId.equals(item.getId()))
                .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
        return new Cart(id, newItems, createdAt, LocalDateTime.now());
    }

    public Cart updateItem(CartItem updatedItem) {
        List<CartItem> newItems = items.stream()
                .map(item -> item.getId().equals(updatedItem.getId()) ? updatedItem : item)
                .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
        return new Cart(id, newItems, createdAt, LocalDateTime.now());
    }

    public List<CartItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public int getItemCount() {
        return items.size();
    }

    private Money calculateTotal() {
        return items.stream()
                .map(CartItem::getTotalPrice)
                .reduce(Money.zero("USD"), Money::add);
    }
}