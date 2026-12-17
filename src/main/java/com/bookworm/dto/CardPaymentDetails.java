package com.bookworm.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record CardPaymentDetails(
        @NotBlank @Pattern(regexp = "\\d{13,19}", message = "must be 13-19 digits") String cardNumber,
        @NotBlank String cardHolderName,
        @NotNull @Min(1) @Max(12) Integer expiryMonth,
        @NotNull @Min(2024) Integer expiryYear,
        @NotBlank @Pattern(regexp = "\\d{3,4}", message = "must be 3 or 4 digits") String cvv) {
}
