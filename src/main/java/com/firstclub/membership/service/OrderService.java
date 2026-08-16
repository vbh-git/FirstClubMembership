package com.firstclub.membership.service;

import com.firstclub.membership.dto.CreateOrderRequest;
import com.firstclub.membership.dto.OrderDto;
import com.firstclub.membership.entity.Order;
import com.firstclub.membership.entity.OrderStatus;
import com.firstclub.membership.exception.ConflictException;
import com.firstclub.membership.exception.ValidationException;
import com.firstclub.membership.infra.DataAccessException;
import com.firstclub.membership.infra.TransactionTemplate;
import com.firstclub.membership.repository.OrderRepository;
import com.firstclub.membership.validator.CreateOrderValidator;

import java.util.Optional;

public final class OrderService {

    private final OrderRepository orders;
    private final CreateOrderValidator validator;
    private final TierService tierService;
    private final TransactionTemplate tx;

    public OrderService(OrderRepository orders, CreateOrderValidator validator, TierService tierService, TransactionTemplate tx) {
        this.orders = orders;
        this.validator = validator;
        this.tierService = tierService;
        this.tx = tx;
    }

    public OrderDto create(CreateOrderRequest request, String idempotencyKey) {
        requireKey(idempotencyKey);
        Optional<Order> replay = tx.execute(() -> orders.findByKey(idempotencyKey));
        if (replay.isPresent()) {
            return toDto(replay.get());
        }
        try {
            return tx.execute(() -> {
                validator.validate(request);
                Long id = orders.insert(request.userId(), request.totalAmount(), OrderStatus.PLACED, idempotencyKey)
                        .orElseThrow(() -> new IllegalStateException("Failed to create order"));
                Order order = orders.findById(id).orElseThrow();
                var evaluation = tierService.evaluateAndApplyUpgrade(request.userId());
                String tierAfter = evaluation == null ? null : evaluation.computedTier();
                return new OrderDto(order.id(), order.userId(), order.totalAmount(), order.status().name(),
                        order.orderDate(), tierAfter);
            });
        } catch (DataAccessException e) {
            if (e.isDuplicateKey()) {
                return tx.execute(() -> toDto(orders.findByKey(idempotencyKey)
                        .orElseThrow(() -> new ConflictException("Concurrent order create; please retry"))));
            }
            throw e;
        }
    }

    private void requireKey(String key) {
        if (key == null || key.isBlank()) {
            throw new ValidationException("Idempotency-Key header is required");
        }
        if (key.length() > 64) {
            throw new ValidationException("Idempotency-Key must be at most 64 characters");
        }
    }

    private OrderDto toDto(Order order) {
        return new OrderDto(order.id(), order.userId(), order.totalAmount(), order.status().name(),
                order.orderDate(), null);
    }
}
