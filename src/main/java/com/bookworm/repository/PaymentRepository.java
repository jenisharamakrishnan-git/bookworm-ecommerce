package com.bookworm.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bookworm.entity.Payment;
import com.bookworm.entity.PaymentStatus;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    Optional<Payment> findByUserIdAndIdempotencyKey(UUID userId, String idempotencyKey);

    Optional<Payment> findFirstByOrderIdAndStatusOrderByProcessedAtDesc(UUID orderId, PaymentStatus status);
}
