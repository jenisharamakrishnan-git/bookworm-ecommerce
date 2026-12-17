package com.bookworm.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.bookworm.dto.BuyAgainResponse;
import com.bookworm.dto.CancelOrderRequest;
import com.bookworm.dto.CheckoutRequest;
import com.bookworm.dto.OrderResponse;
import com.bookworm.dto.PageResponse;
import com.bookworm.entity.OrderStatus;
import com.bookworm.security.AuthenticatedUser;
import com.bookworm.service.OrderService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse checkout(@AuthenticationPrincipal AuthenticatedUser user,
                                  @Valid @RequestBody CheckoutRequest request) {
        return orderService.checkout(user.id(), request);
    }

    @GetMapping
    public PageResponse<OrderResponse> list(@AuthenticationPrincipal AuthenticatedUser user,
                                            @RequestParam(required = false) OrderStatus status,
                                            @RequestParam(defaultValue = "0") @Min(0) int page,
                                            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return orderService.list(user.id(), status, page, size);
    }

    @PostMapping("/{orderId}/buy-again")
    public BuyAgainResponse buyAgain(@AuthenticationPrincipal AuthenticatedUser user,
                                     @PathVariable UUID orderId) {
        return orderService.buyAgain(user.id(), orderId);
    }

    @PostMapping("/{orderId}/cancel")
    public OrderResponse cancel(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID orderId,
                                @Valid @RequestBody(required = false) CancelOrderRequest request) {
        return orderService.cancel(user.id(), orderId, request);
    }
}
