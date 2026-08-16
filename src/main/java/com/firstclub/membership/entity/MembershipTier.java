package com.firstclub.membership.entity;

import java.time.LocalDateTime;

public record MembershipTier(Long id, String code, String description, int level, LocalDateTime createdAt) {
}
