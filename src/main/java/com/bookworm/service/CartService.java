package com.bookworm.service;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bookworm.dto.AddCartItemRequest;
import com.bookworm.dto.CartResponse;
import com.bookworm.dto.UpdateCartItemRequest;
import com.bookworm.entity.Book;
import com.bookworm.entity.Cart;
import com.bookworm.entity.CartItem;
import com.bookworm.exception.ApiException;
import com.bookworm.repository.BookRepository;
import com.bookworm.repository.CartRepository;
import com.bookworm.repository.UserRepository;

@Service
@Transactional
public class CartService {

    static final int MAX_QUANTITY_PER_ITEM = 20;

    private final CartRepository cartRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;

    public CartService(CartRepository cartRepository, BookRepository bookRepository,
                       UserRepository userRepository) {
        this.cartRepository = cartRepository;
        this.bookRepository = bookRepository;
        this.userRepository = userRepository;
    }

    public CartResponse getCart(UUID userId) {
        return CartResponse.from(getOrCreateCart(userId));
    }

    public CartResponse addItem(UUID userId, AddCartItemRequest request) {
        Cart cart = getOrCreateCart(userId);
        Book book = bookRepository.findById(request.bookId())
                .orElseThrow(() -> ApiException.notFound("BOOK_NOT_FOUND", "Book not found."));

        CartItem item = cart.getItems().stream()
                .filter(i -> i.getBook().getId().equals(book.getId()))
                .findFirst()
                .orElse(null);
        int newQuantity = request.quantityOrDefault() + (item == null ? 0 : item.getQuantity());
        validateQuantity(book, newQuantity);

        if (item == null) {
            item = new CartItem();
            item.setCart(cart);
            item.setBook(book);
            cart.getItems().add(item);
        }
        item.setQuantity(newQuantity);
        cartRepository.saveAndFlush(cart);
        return CartResponse.from(cart);
    }

    public CartResponse updateItem(UUID userId, UUID itemId, UpdateCartItemRequest request) {
        Cart cart = getOrCreateCart(userId);
        CartItem item = findItem(cart, itemId);
        validateQuantity(item.getBook(), request.quantity());
        item.setQuantity(request.quantity());
        cartRepository.saveAndFlush(cart);
        return CartResponse.from(cart);
    }

    public CartResponse removeItem(UUID userId, UUID itemId) {
        Cart cart = getOrCreateCart(userId);
        CartItem item = findItem(cart, itemId);
        cart.getItems().remove(item);
        cartRepository.saveAndFlush(cart);
        return CartResponse.from(cart);
    }

    /** Shared with {@link OrderService} for the buy-again flow. */
    Cart getOrCreateCart(UUID userId) {
        return cartRepository.findByUserId(userId).orElseGet(() -> {
            Cart cart = new Cart();
            cart.setUser(userRepository.getReferenceById(userId));
            return cartRepository.save(cart);
        });
    }

    private CartItem findItem(Cart cart, UUID itemId) {
        return cart.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("CART_ITEM_NOT_FOUND", "Cart item not found."));
    }

    private void validateQuantity(Book book, int quantity) {
        if (quantity > MAX_QUANTITY_PER_ITEM) {
            throw ApiException.badRequest("QUANTITY_LIMIT_EXCEEDED",
                    "At most " + MAX_QUANTITY_PER_ITEM + " copies of a book can be added to the cart.");
        }
        if (quantity > book.getStockQuantity()) {
            throw ApiException.conflict("INSUFFICIENT_STOCK",
                    "Only " + book.getStockQuantity() + " copies of '" + book.getTitle() + "' are in stock.");
        }
    }
}
