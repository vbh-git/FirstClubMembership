package com.firstclub.membership.entity;

import java.time.LocalDateTime;

public record Membership(Long id, Long userId, Long planId, Long tierId, MembershipStatus status,
                         LocalDateTime startDate, LocalDateTime endDate, String idempotencyKey,
                         long version, LocalDateTime createdAt, LocalDateTime updatedAt) {
}
