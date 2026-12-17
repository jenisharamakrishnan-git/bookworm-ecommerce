package com.bookworm.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.bookworm.entity.Order;
import com.bookworm.entity.OrderStatus;
import com.bookworm.entity.PaymentStatus;

public record OrderResponse(
        UUID id,
        OrderStatus status,
        List<OrderItemResponse> items,
        AddressResponse shippingAddress,
        BigDecimal subtotal,
        String couponCode,
        BigDecimal couponDiscount,
        int giftPointsRedeemed,
        BigDecimal giftPointsDiscount,
        BigDecimal shippingFee,
        BigDecimal totalAmount,
        int giftPointsEarned,
        PaymentStatus paymentStatus,
        LocalDate tentativeDeliveryDate,
        Instant createdAt,
        Instant cancellableUntil,
        boolean cancellable) {

    public static OrderResponse from(Order o, Instant now) {
        return new OrderResponse(o.getId(), o.getStatus(),
                o.getItems().stream().map(OrderItemResponse::from).toList(),
                AddressResponse.from(o.getShippingAddress()), o.getSubtotal(), o.getCouponCode(),
                o.getCouponDiscount(), o.getGiftPointsRedeemed(), o.getGiftPointsDiscount(),
                o.getShippingFee(), o.getTotalAmount(), o.getGiftPointsEarned(), o.getPaymentStatus(),
                o.getTentativeDeliveryDate(), o.getCreatedAt(), o.cancellableUntil(), o.isCancellableAt(now));
    }
}
