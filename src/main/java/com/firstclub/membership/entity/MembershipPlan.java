package com.firstclub.membership.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MembershipPlan(Long id, String code, String description, BigDecimal price,
                             int duration, PlanUnit durationUnit, boolean active, LocalDateTime createdAt) {
}
