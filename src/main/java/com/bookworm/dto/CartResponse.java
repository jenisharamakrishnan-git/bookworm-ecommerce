package com.bookworm.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import com.bookworm.entity.Cart;

public record CartResponse(UUID id, List<CartItemResponse> items, int totalItems, BigDecimal subtotal) {

    public static CartResponse from(Cart cart) {
        List<CartItemResponse> items = cart.getItems().stream().map(CartItemResponse::from).toList();
        int totalItems = items.stream().mapToInt(CartItemResponse::quantity).sum();
        BigDecimal subtotal = items.stream().map(CartItemResponse::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartResponse(cart.getId(), items, totalItems, subtotal);
    }
}
