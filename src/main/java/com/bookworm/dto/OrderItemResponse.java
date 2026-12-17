package com.bookworm.dto;

import java.math.BigDecimal;
import java.util.UUID;

import com.bookworm.entity.OrderItem;

public record OrderItemResponse(UUID bookId, String title, int quantity, BigDecimal unitPrice,
                                BigDecimal lineTotal) {

    public static OrderItemResponse from(OrderItem item) {
        return new OrderItemResponse(item.getBook().getId(), item.getTitle(), item.getQuantity(),
                item.getUnitPrice(), item.getLineTotal());
    }
}
