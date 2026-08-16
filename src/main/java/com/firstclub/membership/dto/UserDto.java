package com.firstclub.membership.dto;

import java.time.LocalDateTime;

public record UserDto(long id, String name, String email, String cohort, LocalDateTime createdAt) {
}
