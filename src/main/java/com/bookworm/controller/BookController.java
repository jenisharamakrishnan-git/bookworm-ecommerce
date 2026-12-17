package com.bookworm.controller;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bookworm.dto.BookDetailResponse;
import com.bookworm.dto.BookSummaryResponse;
import com.bookworm.dto.PageResponse;
import com.bookworm.entity.BookFormat;
import com.bookworm.security.AuthenticatedUser;
import com.bookworm.service.BookService;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/api/books")
public class BookController {

    private final BookService bookService;

    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    @SecurityRequirements
    @GetMapping
    public PageResponse<BookSummaryResponse> list(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) BookFormat format,
            @RequestParam(required = false) @Min(0) BigDecimal minPrice,
            @RequestParam(required = false) @Min(0) BigDecimal maxPrice,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return bookService.search(category, brand, language, format, minPrice, maxPrice, search, page, size);
    }

    /** Declared as a literal path so it takes precedence over {@code /{id}}. */
    @GetMapping("/recommendations")
    public List<BookSummaryResponse> recommendations(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int limit) {
        return bookService.getRecommendations(user.id(), limit);
    }

    @SecurityRequirements
    @GetMapping("/{id}")
    public BookDetailResponse get(@PathVariable UUID id, @RequestParam(required = false) String pincode) {
        return bookService.getById(id, pincode);
    }

    @SecurityRequirements
    @GetMapping("/{id}/related")
    public List<BookSummaryResponse> related(@PathVariable UUID id,
                                             @RequestParam(defaultValue = "10") @Min(1) @Max(50) int limit) {
        return bookService.getRelated(id, limit);
    }
}
