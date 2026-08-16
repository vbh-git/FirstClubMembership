package com.firstclub.membership.dto;

public record SubscribeRequest(Long userId, Long planId, Long tierId) {
}
