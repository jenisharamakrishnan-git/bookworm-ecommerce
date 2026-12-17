package com.bookworm.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.bookworm.entity.Book;
import com.bookworm.entity.BookFormat;

public record BookDetailResponse(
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
        boolean inStock,
        String description,
        Integer pages,
        LocalDate publishedDate,
        int stockQuantity,
        AuthorResponse authorDetails,
        int reviewCount,
        List<ReviewResponse> reviews,
        LocalDate tentativeDeliveryDate) {

    public static BookDetailResponse from(Book book, LocalDate tentativeDeliveryDate) {
        List<ReviewResponse> reviews = book.getReviews().stream().map(ReviewResponse::from).toList();
        return new BookDetailResponse(book.getId(), book.getTitle(), book.getAuthor().getName(),
                book.getIsbn(), book.getCategory(), book.getBrand(), book.getLanguage(), book.getFormat(),
                book.getPrice(), book.getMrp(), book.getAverageRating(), book.getCoverImageUrl(),
                book.isInStock(), book.getDescription(), book.getPages(), book.getPublishedDate(),
                book.getStockQuantity(), AuthorResponse.from(book.getAuthor()), reviews.size(), reviews,
                tentativeDeliveryDate);
    }
}
