package com.firstclub.membership.dto;

import java.math.BigDecimal;

public record TierCriteriaDto(String criteriaType, BigDecimal thresholdValue, String thresholdText,
                              Integer window, String windowUnit) {
}
