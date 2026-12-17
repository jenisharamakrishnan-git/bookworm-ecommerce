package com.bookworm.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.bookworm.entity.Book;
import com.bookworm.entity.OrderStatus;

public interface BookRepository extends JpaRepository<Book, UUID>, JpaSpecificationExecutor<Book> {

    @Query("""
            select b from Book b
            where b.id <> :bookId
              and (b.category = :category or b.author.id = :authorId)
            order by b.averageRating desc, b.title asc
            """)
    List<Book> findRelated(@Param("bookId") UUID bookId,
                           @Param("category") String category,
                           @Param("authorId") UUID authorId,
                           Pageable pageable);

    /** Books in categories the member has bought from, excluding books already purchased. */
    @Query("""
            select b from Book b
            where b.category in (
                    select oi.book.category from OrderItem oi
                    where oi.order.user.id = :userId and oi.order.status <> :cancelled)
              and b.id not in (
                    select oi.book.id from OrderItem oi
                    where oi.order.user.id = :userId and oi.order.status <> :cancelled)
            order by b.averageRating desc, b.title asc
            """)
    List<Book> findRecommendedByHistory(@Param("userId") UUID userId,
                                        @Param("cancelled") OrderStatus cancelled,
                                        Pageable pageable);

    /** Popular fallback: top rated books the member has not purchased yet. */
    @Query("""
            select b from Book b
            where b.id not in (
                    select oi.book.id from OrderItem oi
                    where oi.order.user.id = :userId and oi.order.status <> :cancelled)
            order by b.averageRating desc, b.title asc
            """)
    List<Book> findTopRatedNotPurchased(@Param("userId") UUID userId,
                                        @Param("cancelled") OrderStatus cancelled,
                                        Pageable pageable);

    /**
     * Atomically reserves stock. Returns the number of updated rows: 0 means there was not enough stock.
     * Being a single conditional UPDATE it cannot oversell under concurrent checkouts.
     */
    @Modifying
    @Query("update Book b set b.stockQuantity = b.stockQuantity - :qty "
            + "where b.id = :id and b.stockQuantity >= :qty")
    int decreaseStock(@Param("id") UUID id, @Param("qty") int qty);

    @Modifying
    @Query("update Book b set b.stockQuantity = b.stockQuantity + :qty where b.id = :id")
    int increaseStock(@Param("id") UUID id, @Param("qty") int qty);
}
