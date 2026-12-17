package com.bookworm.dto;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(String code, String message, List<FieldIssue> details, Instant timestamp) {

    public record FieldIssue(String field, String issue) {
    }

    public static ErrorResponse of(String code, String message) {
        return new ErrorResponse(code, message, null, Instant.now());
    }

    public static ErrorResponse of(String code, String message, List<FieldIssue> details) {
        return new ErrorResponse(code, message, details, Instant.now());
    }
}
