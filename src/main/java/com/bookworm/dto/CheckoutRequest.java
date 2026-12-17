package com.bookworm.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record CheckoutRequest(
        @NotNull UUID addressId,
        String couponCode,
        Boolean redeemGiftPoints) {

    public boolean shouldRedeemGiftPoints() {
        return Boolean.TRUE.equals(redeemGiftPoints);
    }
}
