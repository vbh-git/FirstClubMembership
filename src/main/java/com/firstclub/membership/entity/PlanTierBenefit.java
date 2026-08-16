package com.firstclub.membership.entity;

public record PlanTierBenefit(Long planId, Long tierId, String benefitCode, String benefitDescription, String valueJson) {
}
