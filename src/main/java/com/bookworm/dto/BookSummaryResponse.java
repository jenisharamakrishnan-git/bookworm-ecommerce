package com.bookworm.dto;

import java.math.BigDecimal;
import java.util.UUID;

import com.bookworm.entity.Book;
import com.bookworm.entity.BookFormat;

public record BookSummaryResponse(
        UUID id,
        String title,
        String author,
        String isbn,
        String category,
        String brand,
        String language,
        BookFormat format,
        BigDecimal price,
        BigDecimal mrp,
        double averageRating,
        String coverImageUrl,
        boolean inStock) {

    public static BookSummaryResponse from(Book book) {
        return new BookSummaryResponse(book.getId(), book.getTitle(), book.getAuthor().getName(),
                book.getIsbn(), book.getCategory(), book.getBrand(), book.getLanguage(), book.getFormat(),
                book.getPrice(), book.getMrp(), book.getAverageRating(), book.getCoverImageUrl(),
                book.isInStock());
    }
}
