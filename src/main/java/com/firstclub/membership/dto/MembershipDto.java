package com.firstclub.membership.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MembershipDto(long membershipId, long userId, String plan, String tier, String status,
                            LocalDateTime startDate, LocalDateTime endDate, BigDecimal price) {
}
