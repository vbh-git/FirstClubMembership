package com.firstclub.membership.dto;

public record EvaluationDto(long userId, String computedTier, String previousTier, String reason, boolean membershipUpdated) {
}
