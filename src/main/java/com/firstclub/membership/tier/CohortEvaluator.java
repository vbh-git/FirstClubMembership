package com.firstclub.membership.tier;

import com.firstclub.membership.entity.CriteriaType;
import com.firstclub.membership.entity.TierCriteria;

public final class CohortEvaluator implements TierCriterionEvaluator {

    @Override
    public CriteriaType type() {
        return CriteriaType.COHORT;
    }

    @Override
    public boolean satisfied(TierContext context) {
        TierCriteria criteria = context.criteriaFor(type());
        String cohort = context.user().cohort();
        return cohort != null && cohort.equalsIgnoreCase(criteria.thresholdText());
    }
}
