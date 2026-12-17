package com.bookworm.service;

import java.time.Clock;
import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.bookworm.exception.ApiException;

/**
 * Estimates the delivery date from the destination pincode. The closer the destination is to the warehouse
 * pincode (shared leading digits), the faster the delivery.
 */
@Service
public class DeliveryService {

    private static final int PROCESSING_DAYS = 1;
    private static final int RESTOCK_DAYS = 5;

    private final Clock clock;
    private final String warehousePincode;

    public DeliveryService(Clock clock, @Value("${bookworm.delivery.warehouse-pincode}") String warehousePincode) {
        this.clock = clock;
        this.warehousePincode = warehousePincode;
    }

    /** Estimate using the warehouse pincode as destination (used when the caller does not supply one). */
    public LocalDate estimate(boolean inStock) {
        return estimate(warehousePincode, inStock);
    }

    public LocalDate estimate(String pincode, boolean inStock) {
        String destination = (pincode == null || pincode.isBlank()) ? warehousePincode : pincode.trim();
        if (!destination.matches("\\d{6}")) {
            throw ApiException.badRequest("INVALID_PINCODE", "Pincode must be exactly 6 digits.");
        }
        int days = PROCESSING_DAYS + transitDays(destination) + (inStock ? 0 : RESTOCK_DAYS);
        return LocalDate.now(clock).plusDays(days);
    }

    private int transitDays(String destination) {
        if (destination.regionMatches(0, warehousePincode, 0, 3)) {
            return 1;
        }
        if (destination.regionMatches(0, warehousePincode, 0, 2)) {
            return 2;
        }
        if (destination.charAt(0) == warehousePincode.charAt(0)) {
            return 3;
        }
        return 5;
    }
}
