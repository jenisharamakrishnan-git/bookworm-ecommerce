package com.bookworm.dto;

import java.time.Instant;
import java.util.UUID;

import com.bookworm.entity.User;

public record UserResponse(UUID id, String name, String email, String phone, int giftPoints, Instant createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getPhone(),
                user.getGiftPoints(), user.getCreatedAt());
    }
}
