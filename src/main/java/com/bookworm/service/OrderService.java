package com.bookworm.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bookworm.dto.BuyAgainResponse;
import com.bookworm.dto.CancelOrderRequest;
import com.bookworm.dto.CartResponse;
import com.bookworm.dto.CheckoutRequest;
import com.bookworm.dto.OrderResponse;
import com.bookworm.dto.PageResponse;
import com.bookworm.entity.Address;
import com.bookworm.entity.Book;
import com.bookworm.entity.Cart;
import com.bookworm.entity.CartItem;
import com.bookworm.entity.Coupon;
import com.bookworm.entity.Order;
import com.bookworm.entity.OrderItem;
import com.bookworm.entity.OrderStatus;
import com.bookworm.entity.PaymentStatus;
import com.bookworm.entity.User;
import com.bookworm.exception.ApiException;
import com.bookworm.repository.AddressRepository;
import com.bookworm.repository.BookRepository;
import com.bookworm.repository.CouponRepository;
import com.bookworm.repository.OrderRepository;
import com.bookworm.repository.UserRepository;

@Service
@Transactional
public class OrderService {

    /** Orders at or above this amount (after coupon) ship free. */
    static final BigDecimal FREE_SHIPPING_THRESHOLD = new BigDecimal("499.00");
    static final BigDecimal SHIPPING_FEE = new BigDecimal("49.00");
    /** Gift points earned = this percentage of the amount paid, rounded down. */
    static final int GIFT_POINTS_EARN_PERCENT = 5;

    private final OrderRepository orderRepository;
    private final CartService cartService;
    private final AddressRepository addressRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;
    private final CouponRepository couponRepository;
    private final DeliveryService deliveryService;
    private final Clock clock;

    public OrderService(OrderRepository orderRepository, CartService cartService,
                        AddressRepository addressRepository, BookRepository bookRepository,
                        UserRepository userRepository, CouponRepository couponRepository,
                        DeliveryService deliveryService, Clock clock) {
        this.orderRepository = orderRepository;
        this.cartService = cartService;
        this.addressRepository = addressRepository;
        this.bookRepository = bookRepository;
        this.userRepository = userRepository;
        this.couponRepository = couponRepository;
        this.deliveryService = deliveryService;
        this.clock = clock;
    }

    public OrderResponse checkout(UUID userId, CheckoutRequest request) {
        Instant now = clock.instant();
        // Lock the member row so concurrent checkouts cannot spend the same gift points twice.
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> ApiException.unauthorized("UNAUTHORIZED", "User no longer exists."));

        Address address = addressRepository.findByIdAndUserId(request.addressId(), userId)
                .orElseThrow(() -> ApiException.notFound("ADDRESS_NOT_FOUND", "Address not found."));

        Cart cart = cartService.getOrCreateCart(userId);
        if (cart.getItems().isEmpty()) {
            throw ApiException.badRequest("EMPTY_CART", "Your cart is empty.");
        }

        Order order = new Order();
        order.setUser(user);
        order.setShippingAddress(address);
        order.setStatus(OrderStatus.PENDING);
        order.setPaymentStatus(PaymentStatus.UNPAID);
        order.setCreatedAt(now);

        // Reserve stock in a stable order (by book id) to avoid deadlocks between concurrent checkouts.
        BigDecimal subtotal = BigDecimal.ZERO;
        List<CartItem> cartItems = new ArrayList<>(cart.getItems());
        cartItems.sort(Comparator.comparing(i -> i.getBook().getId()));
        for (CartItem ci : cartItems) {
            Book book = ci.getBook();
            if (bookRepository.decreaseStock(book.getId(), ci.getQuantity()) == 0) {
                throw ApiException.conflict("INSUFFICIENT_STOCK",
                        "'" + book.getTitle() + "' does not have enough stock for the requested quantity.");
            }
            OrderItem oi = new OrderItem();
            oi.setOrder(order);
            oi.setBook(book);
            oi.setTitle(book.getTitle());
            oi.setQuantity(ci.getQuantity());
            oi.setUnitPrice(book.getPrice());
            oi.setLineTotal(book.getPrice().multiply(BigDecimal.valueOf(ci.getQuantity())));
            order.getItems().add(oi);
            subtotal = subtotal.add(oi.getLineTotal());
        }
        order.setSubtotal(subtotal);

        BigDecimal couponDiscount = BigDecimal.ZERO;
        if (request.couponCode() != null && !request.couponCode().isBlank()) {
            Coupon coupon = validateCoupon(request.couponCode().trim(), subtotal, now);
            couponDiscount = computeCouponDiscount(coupon, subtotal);
            order.setCouponCode(coupon.getCode());
        }
        order.setCouponDiscount(couponDiscount);

        BigDecimal afterCoupon = subtotal.subtract(couponDiscount);
        BigDecimal shippingFee = afterCoupon.compareTo(FREE_SHIPPING_THRESHOLD) >= 0
                ? BigDecimal.ZERO : SHIPPING_FEE;
        order.setShippingFee(shippingFee);
        BigDecimal payable = afterCoupon.add(shippingFee);

        // 1 gift point = 1 currency unit; whole points only, never more than the amount payable.
        int pointsRedeemed = 0;
        if (request.shouldRedeemGiftPoints()) {
            int maxByAmount = payable.setScale(0, RoundingMode.DOWN).intValue();
            pointsRedeemed = Math.min(user.getGiftPoints(), maxByAmount);
            user.setGiftPoints(user.getGiftPoints() - pointsRedeemed);
        }
        order.setGiftPointsRedeemed(pointsRedeemed);
        order.setGiftPointsDiscount(BigDecimal.valueOf(pointsRedeemed).setScale(2));

        BigDecimal total = payable.subtract(order.getGiftPointsDiscount());
        order.setTotalAmount(total);
        order.setGiftPointsEarned(total.multiply(BigDecimal.valueOf(GIFT_POINTS_EARN_PERCENT))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.DOWN).intValue());
        order.setTentativeDeliveryDate(deliveryService.estimate(address.getPostalCode(), true));

        Order saved = orderRepository.save(order);
        cart.getItems().clear();
        return OrderResponse.from(saved, now);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> list(UUID userId, OrderStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by("id")));
        Page<Order> orders = status == null
                ? orderRepository.findByUserId(userId, pageable)
                : orderRepository.findByUserIdAndStatus(userId, status, pageable);
        Instant now = clock.instant();
        return PageResponse.from(orders.map(o -> OrderResponse.from(o, now)));
    }

    public BuyAgainResponse buyAgain(UUID userId, UUID orderId) {
        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "Order not found."));
        Cart cart = cartService.getOrCreateCart(userId);

        List<UUID> unavailable = new ArrayList<>();
        for (OrderItem oi : order.getItems()) {
            Book book = bookRepository.findById(oi.getBook().getId()).orElse(null);
            CartItem existing = cart.getItems().stream()
                    .filter(ci -> ci.getBook().getId().equals(oi.getBook().getId()))
                    .findFirst().orElse(null);
            int current = existing == null ? 0 : existing.getQuantity();
            int target = book == null ? 0
                    : Math.min(current + oi.getQuantity(), Math.min(book.getStockQuantity(),
                            CartService.MAX_QUANTITY_PER_ITEM));
            if (book == null || target <= current) {
                unavailable.add(oi.getBook().getId());
                continue;
            }
            if (existing == null) {
                existing = new CartItem();
                existing.setCart(cart);
                existing.setBook(book);
                cart.getItems().add(existing);
            }
            existing.setQuantity(target);
        }
        return new BuyAgainResponse(CartResponse.from(cart), unavailable);
    }

    public OrderResponse cancel(UUID userId, UUID orderId, CancelOrderRequest request) {
        Instant now = clock.instant();
        Order order = orderRepository.findByIdAndUserIdForUpdate(orderId, userId)
                .orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "Order not found."));

        if (!order.isStatusCancellable()) {
            throw ApiException.conflict("ORDER_NOT_CANCELLABLE",
                    "Only PENDING or CONFIRMED orders can be cancelled; this order is " + order.getStatus() + ".");
        }
        if (!order.isWithinCancellationWindow(now)) {
            throw ApiException.conflict("CANCELLATION_WINDOW_EXPIRED",
                    "Orders can only be cancelled within 48 hours of creation.");
        }

        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> ApiException.unauthorized("UNAUTHORIZED", "User no longer exists."));

        for (OrderItem oi : order.getItems()) {
            bookRepository.increaseStock(oi.getBook().getId(), oi.getQuantity());
        }
        int points = user.getGiftPoints() + order.getGiftPointsRedeemed();
        if (order.getPaymentStatus() == PaymentStatus.SUCCESS) {
            // Earned points were credited on payment; take them back along with the refund.
            points = Math.max(0, points - order.getGiftPointsEarned());
            order.setPaymentStatus(PaymentStatus.REFUNDED);
        }
        user.setGiftPoints(points);

        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledAt(now);
        order.setCancellationReason(request == null ? null : request.reason());
        return OrderResponse.from(order, now);
    }

    private Coupon validateCoupon(String code, BigDecimal subtotal, Instant now) {
        Coupon coupon = couponRepository.findByCodeIgnoreCase(code)
                .orElseThrow(() -> ApiException.badRequest("INVALID_COUPON", "Coupon code is not valid."));
        if (!coupon.isActive() || (coupon.getExpiresAt() != null && coupon.getExpiresAt().isBefore(now))) {
            throw ApiException.badRequest("COUPON_EXPIRED", "Coupon is no longer active.");
        }
        if (subtotal.compareTo(coupon.getMinOrderAmount()) < 0) {
            throw ApiException.badRequest("COUPON_MIN_ORDER_NOT_MET",
                    "Coupon requires a minimum order of " + coupon.getMinOrderAmount() + ".");
        }
        return coupon;
    }

    private BigDecimal computeCouponDiscount(Coupon coupon, BigDecimal subtotal) {
        BigDecimal discount = subtotal.multiply(BigDecimal.valueOf(coupon.getDiscountPercent()))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        if (coupon.getMaxDiscount() != null && discount.compareTo(coupon.getMaxDiscount()) > 0) {
            discount = coupon.getMaxDiscount();
        }
        return discount.min(subtotal);
    }
}
