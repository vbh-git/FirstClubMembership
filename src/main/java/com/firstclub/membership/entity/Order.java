package com.firstclub.membership.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Order(Long id, Long userId, BigDecimal totalAmount, OrderStatus status,
                    String idempotencyKey, LocalDateTime orderDate) {
}
