package com.bookworm.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.bookworm.entity.Payment;
import com.bookworm.entity.PaymentMethod;
import com.bookworm.entity.PaymentStatus;

public record PaymentResponse(UUID paymentId, UUID orderId, PaymentStatus status, BigDecimal amount,
                              PaymentMethod paymentMethod, String transactionReference, String failureReason,
                              Instant processedAt) {

    public static PaymentResponse from(Payment p) {
        return new PaymentResponse(p.getId(), p.getOrder().getId(), p.getStatus(), p.getAmount(),
                p.getPaymentMethod(), p.getTransactionReference(), p.getFailureReason(), p.getProcessedAt());
    }
}
