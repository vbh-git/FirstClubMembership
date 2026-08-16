package com.firstclub.membership.entity;

import java.time.LocalDateTime;

public record User(Long id, String name, String email, String cohort, LocalDateTime createdAt) {
}
