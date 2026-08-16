package com.firstclub.membership.repository;

import com.firstclub.membership.entity.Order;
import com.firstclub.membership.entity.OrderStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface OrderRepository {

    Optional<Long> insert(long userId, BigDecimal totalAmount, OrderStatus status, String idempotencyKey);

    Optional<Order> findById(long id);

    Optional<Order> findByKey(String idempotencyKey);

    List<Order> findAllByUser(long userId);
}
