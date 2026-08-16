package com.firstclub.membership.tier;

import com.firstclub.membership.entity.CriteriaType;
import com.firstclub.membership.entity.TierCriteria;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class OrderValueEvaluator implements TierCriterionEvaluator {

    @Override
    public CriteriaType type() {
        return CriteriaType.TOTAL_ORDER_VALUE_MONTHLY;
    }

    @Override
    public boolean satisfied(TierContext context) {
        TierCriteria criteria = context.criteriaFor(type());
        LocalDateTime cutoff = Windows.cutoff(criteria, context.now());
        BigDecimal total = context.orders().stream()
                .filter(o -> o.orderDate().isAfter(cutoff))
                .map(o -> o.totalAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return total.compareTo(criteria.thresholdValue()) >= 0;
    }
}
