package com.firstclub.membership.entity;

import java.math.BigDecimal;

public record TierCriteria(Long id, Long tierId, CriteriaType criteriaType,
                           BigDecimal thresholdValue, String thresholdText,
                           Integer window, PlanUnit windowUnit) {
}
