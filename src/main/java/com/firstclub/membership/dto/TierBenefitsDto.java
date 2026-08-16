package com.firstclub.membership.dto;

import java.util.List;

public record TierBenefitsDto(String tier, List<BenefitDto> benefits) {
}
