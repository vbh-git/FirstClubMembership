package com.firstclub.membership.dto;

import java.math.BigDecimal;
import java.util.List;

public record PlanDto(long id, String code, String description, BigDecimal price,
                      int duration, String durationUnit, List<TierBenefitsDto> tierBenefits) {
}
