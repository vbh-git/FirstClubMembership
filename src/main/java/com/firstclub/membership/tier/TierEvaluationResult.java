package com.firstclub.membership.tier;

import com.firstclub.membership.entity.MembershipTier;

public record TierEvaluationResult(MembershipTier tier, String reason) {

    public static final TierEvaluationResult NONE = new TierEvaluationResult(null, "No tier satisfied");

    public boolean satisfied() {
        return tier != null;
    }
}
