package com.bookworm.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bookworm.dto.BookDetailResponse;
import com.bookworm.dto.BookSummaryResponse;
import com.bookworm.dto.PageResponse;
import com.bookworm.entity.Book;
import com.bookworm.entity.BookFormat;
import com.bookworm.entity.OrderStatus;
import com.bookworm.exception.ApiException;
import com.bookworm.repository.BookRepository;
import com.bookworm.repository.BookSpecifications;

@Service
@Transactional(readOnly = true)
public class BookService {

    private final BookRepository bookRepository;
    private final DeliveryService deliveryService;

    public BookService(BookRepository bookRepository, DeliveryService deliveryService) {
        this.bookRepository = bookRepository;
        this.deliveryService = deliveryService;
    }

    public PageResponse<BookSummaryResponse> search(String category, String brand, String language,
                                                    BookFormat format, BigDecimal minPrice, BigDecimal maxPrice,
                                                    String search, int page, int size) {
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw ApiException.badRequest("INVALID_PRICE_RANGE", "minPrice must not be greater than maxPrice.");
        }
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by("title").ascending().and(Sort.by("id")));
        var result = bookRepository
                .findAll(BookSpecifications.withFilters(category, brand, language, format, minPrice, maxPrice,
                        search), pageable)
                .map(BookSummaryResponse::from);
        return PageResponse.from(result);
    }

    public BookDetailResponse getById(UUID id, String pincode) {
        Book book = findBook(id);
        return BookDetailResponse.from(book, deliveryService.estimate(pincode, book.isInStock()));
    }

    public List<BookSummaryResponse> getRelated(UUID id, int limit) {
        Book book = findBook(id);
        return bookRepository
                .findRelated(book.getId(), book.getCategory(), book.getAuthor().getId(), limitPage(limit))
                .stream().map(BookSummaryResponse::from).toList();
    }

    /**
     * Books from categories the member has ordered before (excluding already purchased titles). When the
     * history yields fewer than {@code limit} books, the remainder is filled with top rated titles.
     */
    public List<BookSummaryResponse> getRecommendations(UUID userId, int limit) {
        Pageable pageable = limitPage(limit);
        List<Book> picks = new ArrayList<>(
                bookRepository.findRecommendedByHistory(userId, OrderStatus.CANCELLED, pageable));
        if (picks.size() < pageable.getPageSize()) {
            Set<UUID> seen = new HashSet<>();
            picks.forEach(b -> seen.add(b.getId()));
            for (Book b : bookRepository.findTopRatedNotPurchased(userId, OrderStatus.CANCELLED, pageable)) {
                if (picks.size() >= pageable.getPageSize()) {
                    break;
                }
                if (seen.add(b.getId())) {
                    picks.add(b);
                }
            }
        }
        return picks.stream().map(BookSummaryResponse::from).toList();
    }

    private Book findBook(UUID id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("BOOK_NOT_FOUND", "Book not found."));
    }

    private Pageable limitPage(int limit) {
        return PageRequest.of(0, Math.min(Math.max(limit, 1), 50));
    }
}
