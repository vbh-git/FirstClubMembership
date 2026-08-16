package com.firstclub.membership.tier;

import com.firstclub.membership.entity.CriteriaType;
import com.firstclub.membership.entity.TierCriteria;

import java.time.LocalDateTime;

public final class OrderCountEvaluator implements TierCriterionEvaluator {

    @Override
    public CriteriaType type() {
        return CriteriaType.ORDER_COUNT;
    }

    @Override
    public boolean satisfied(TierContext context) {
        TierCriteria criteria = context.criteriaFor(type());
        LocalDateTime cutoff = Windows.cutoff(criteria, context.now());
        long count = context.orders().stream()
                .filter(o -> o.orderDate().isAfter(cutoff))
                .count();
        return count >= criteria.thresholdValue().longValue();
    }
}
