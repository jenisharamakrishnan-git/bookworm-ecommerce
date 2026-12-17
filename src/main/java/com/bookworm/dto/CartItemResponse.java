package com.bookworm.dto;

import java.math.BigDecimal;
import java.util.UUID;

import com.bookworm.entity.CartItem;

public record CartItemResponse(UUID id, BookSummaryResponse book, int quantity, BigDecimal unitPrice,
                               BigDecimal lineTotal) {

    public static CartItemResponse from(CartItem item) {
        BigDecimal unitPrice = item.getBook().getPrice();
        return new CartItemResponse(item.getId(), BookSummaryResponse.from(item.getBook()), item.getQuantity(),
                unitPrice, unitPrice.multiply(BigDecimal.valueOf(item.getQuantity())));
    }
}
