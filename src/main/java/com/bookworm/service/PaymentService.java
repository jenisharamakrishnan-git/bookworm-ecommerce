package com.bookworm.service;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bookworm.dto.CardPaymentDetails;
import com.bookworm.dto.ErrorResponse.FieldIssue;
import com.bookworm.dto.PaymentRequest;
import com.bookworm.dto.PaymentResponse;
import com.bookworm.dto.UpiPaymentDetails;
import com.bookworm.dto.WalletPaymentDetails;
import com.bookworm.entity.Order;
import com.bookworm.entity.OrderStatus;
import com.bookworm.entity.Payment;
import com.bookworm.entity.PaymentMethod;
import com.bookworm.entity.PaymentStatus;
import com.bookworm.entity.User;
import com.bookworm.exception.ApiException;
import com.bookworm.repository.OrderRepository;
import com.bookworm.repository.PaymentRepository;
import com.bookworm.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

/**
 * Simulated payment gateway. No real PSP is called and raw payment details are validated but never stored.
 * To exercise the decline path, use a card number ending in {@code 0000}, a VPA starting with {@code fail@},
 * or a wallet id of {@code 0000000000}.
 */
@Service
@Transactional
public class PaymentService {

    private static final int MAX_IDEMPOTENCY_KEY_LENGTH = 128;

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;
    private final Validator validator;
    private final Clock clock;

    public PaymentService(PaymentRepository paymentRepository, OrderRepository orderRepository,
                          UserRepository userRepository, ObjectMapper objectMapper, Validator validator,
                          Clock clock) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
        this.validator = validator;
        this.clock = clock;
    }

    public PaymentResponse process(UUID userId, String idempotencyKey, PaymentRequest request) {
        String key = normaliseKey(idempotencyKey);

        // Serialises concurrent payment attempts for the same order.
        Order order = orderRepository.findByIdAndUserIdForUpdate(request.orderId(), userId)
                .orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "Order not found."));

        if (key != null) {
            Payment previous = paymentRepository.findByUserIdAndIdempotencyKey(userId, key).orElse(null);
            if (previous != null) {
                if (!previous.getOrder().getId().equals(order.getId())
                        || previous.getPaymentMethod() != request.paymentMethod()) {
                    throw ApiException.conflict("IDEMPOTENCY_KEY_REUSED",
                            "This Idempotency-Key was already used for a different request.");
                }
                return PaymentResponse.from(previous);
            }
        }

        if (order.getStatus() != OrderStatus.PENDING || order.getPaymentStatus() == PaymentStatus.SUCCESS) {
            throw ApiException.conflict("ORDER_NOT_PAYABLE",
                    "Order is not payable (status " + order.getStatus() + ", payment " + order.getPaymentStatus() + ").");
        }

        boolean approved = validateAndAuthorise(request);

        Instant now = clock.instant();
        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setUser(order.getUser());
        payment.setPaymentMethod(request.paymentMethod());
        payment.setAmount(order.getTotalAmount());
        payment.setIdempotencyKey(key);
        payment.setProcessedAt(now);

        if (approved) {
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setTransactionReference("TXN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16)
                    .toUpperCase());
            order.setPaymentStatus(PaymentStatus.SUCCESS);
            order.setStatus(OrderStatus.CONFIRMED);
            if (order.getGiftPointsEarned() > 0) {
                User user = userRepository.findByIdForUpdate(userId).orElseThrow();
                user.setGiftPoints(user.getGiftPoints() + order.getGiftPointsEarned());
            }
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason("Payment was declined by the issuer.");
            order.setPaymentStatus(PaymentStatus.FAILED);
        }
        return PaymentResponse.from(paymentRepository.save(payment));
    }

    /** Validates the method-specific details and returns whether the simulated gateway approves. */
    private boolean validateAndAuthorise(PaymentRequest request) {
        PaymentMethod method = request.paymentMethod();
        if (method == PaymentMethod.CREDIT_CARD || method == PaymentMethod.DEBIT_CARD) {
            CardPaymentDetails card = parseDetails(request, CardPaymentDetails.class);
            validateCardExpiry(card);
            return !card.cardNumber().endsWith("0000");
        }
        if (method == PaymentMethod.UPI) {
            UpiPaymentDetails upi = parseDetails(request, UpiPaymentDetails.class);
            return !upi.vpa().toLowerCase().startsWith("fail@");
        }
        WalletPaymentDetails wallet = parseDetails(request, WalletPaymentDetails.class);
        return !"0000000000".equals(wallet.walletId());
    }

    private <T> T parseDetails(PaymentRequest request, Class<T> type) {
        T details;
        try {
            details = objectMapper.convertValue(request.paymentDetails(), type);
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("INVALID_PAYMENT_DETAILS",
                    "paymentDetails does not match payment method " + request.paymentMethod() + ".");
        }
        Set<ConstraintViolation<T>> violations = validator.validate(details);
        if (!violations.isEmpty()) {
            List<FieldIssue> issues = violations.stream()
                    .map(v -> new FieldIssue("paymentDetails." + v.getPropertyPath(), v.getMessage()))
                    .sorted(Comparator.comparing(FieldIssue::field))
                    .toList();
            throw new ApiException(org.springframework.http.HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "Payment details validation failed.", issues);
        }
        return details;
    }

    private void validateCardExpiry(CardPaymentDetails card) {
        java.time.YearMonth expiry = java.time.YearMonth.of(card.expiryYear(), card.expiryMonth());
        if (expiry.isBefore(java.time.YearMonth.now(clock))) {
            throw ApiException.badRequest("CARD_EXPIRED", "The card has expired.");
        }
    }

    private String normaliseKey(String key) {
        if (key == null || key.isBlank()) {
            return null;
        }
        String trimmed = key.trim();
        if (trimmed.length() > MAX_IDEMPOTENCY_KEY_LENGTH) {
            throw ApiException.badRequest("INVALID_IDEMPOTENCY_KEY",
                    "Idempotency-Key must be at most " + MAX_IDEMPOTENCY_KEY_LENGTH + " characters.");
        }
        return trimmed;
    }
}
