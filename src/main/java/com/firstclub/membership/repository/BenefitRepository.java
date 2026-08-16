package com.firstclub.membership.repository;

import com.firstclub.membership.entity.PlanTierBenefit;

import java.util.List;

public interface BenefitRepository {

    List<PlanTierBenefit> forPlanTier(long planId, long tierId);

    List<PlanTierBenefit> forTier(long tierId);
}
