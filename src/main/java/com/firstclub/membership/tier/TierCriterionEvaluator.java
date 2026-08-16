package com.firstclub.membership.tier;

import com.firstclub.membership.entity.CriteriaType;

public interface TierCriterionEvaluator {

    CriteriaType type();

    boolean satisfied(TierContext context);
}
