package com.bookworm.dto;

import java.util.UUID;

import com.bookworm.entity.Author;

public record AuthorResponse(UUID id, String name, String bio, String photoUrl) {

    public static AuthorResponse from(Author author) {
        return new AuthorResponse(author.getId(), author.getName(), author.getBio(), author.getPhotoUrl());
    }
}
