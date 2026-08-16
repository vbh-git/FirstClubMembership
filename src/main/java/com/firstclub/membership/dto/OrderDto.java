package com.firstclub.membership.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderDto(long id, long userId, BigDecimal totalAmount, String status,
                       LocalDateTime orderDate, String tierAfter) {
}
