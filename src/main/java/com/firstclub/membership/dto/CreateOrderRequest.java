package com.firstclub.membership.dto;

import java.math.BigDecimal;

public record CreateOrderRequest(Long userId, BigDecimal totalAmount) {
}
