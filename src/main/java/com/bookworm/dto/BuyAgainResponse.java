package com.bookworm.dto;

import java.util.List;
import java.util.UUID;

public record BuyAgainResponse(CartResponse cart, List<UUID> unavailableBookIds) {
}
