package com.bookworm.dto;

import jakarta.validation.constraints.NotBlank;

public record WalletPaymentDetails(@NotBlank String walletProvider, @NotBlank String walletId) {
}
