package com.bookworm.dto;

import java.util.Map;
import java.util.UUID;

import com.bookworm.entity.PaymentMethod;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/**
 * {@code paymentDetails} is validated against {@link CardPaymentDetails}, {@link UpiPaymentDetails} or
 * {@link WalletPaymentDetails} depending on {@code paymentMethod}.
 */
public record PaymentRequest(
        @NotNull UUID orderId,
        @NotNull PaymentMethod paymentMethod,
        @NotEmpty Map<String, Object> paymentDetails) {
}
