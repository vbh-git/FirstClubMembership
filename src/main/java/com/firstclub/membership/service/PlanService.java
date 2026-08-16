package com.firstclub.membership.service;

import com.firstclub.membership.dto.BenefitDto;
import com.firstclub.membership.dto.PlanDto;
import com.firstclub.membership.dto.TierBenefitsDto;
import com.firstclub.membership.dto.TierCriteriaDto;
import com.firstclub.membership.dto.TierDto;
import com.firstclub.membership.entity.Benefit;
import com.firstclub.membership.entity.MembershipPlan;
import com.firstclub.membership.entity.MembershipTier;
import com.firstclub.membership.entity.PlanTierBenefit;
import com.firstclub.membership.entity.TierCriteria;
import com.firstclub.membership.exception.NotFoundException;
import com.firstclub.membership.infra.TransactionTemplate;
import com.firstclub.membership.repository.BenefitRepository;
import com.firstclub.membership.repository.PlanRepository;
import com.firstclub.membership.repository.TierRepository;

import java.util.ArrayList;
import java.util.List;

public final class PlanService {

    private final PlanRepository plans;
    private final TierRepository tiers;
    private final BenefitRepository benefits;
    private final TransactionTemplate tx;

    public PlanService(PlanRepository plans, TierRepository tiers, BenefitRepository benefits, TransactionTemplate tx) {
        this.plans = plans;
        this.tiers = tiers;
        this.benefits = benefits;
        this.tx = tx;
    }

    public List<PlanDto> listPlans() {
        return tx.execute(() -> plans.findAllActive().stream().map(this::toDto).toList());
    }

    public PlanDto getPlan(long planId) {
        return tx.execute(() -> plans.findById(planId)
                .filter(MembershipPlan::active)
                .map(this::toDto)
                .orElseThrow(() -> new NotFoundException("Plan not found: " + planId)));
    }

    public List<TierDto> listTiers() {
        return tx.execute(() -> tiers.findAllByLevelAsc().stream().map(this::toTierDto).toList());
    }

    private PlanDto toDto(MembershipPlan plan) {
        List<TierBenefitsDto> tierBenefits = new ArrayList<>();
        for (MembershipTier tier : tiers.findAllByLevelAsc()) {
            tierBenefits.add(new TierBenefitsDto(tier.code(), toBenefitDtos(benefits.forPlanTier(plan.id(), tier.id()))));
        }
        return new PlanDto(plan.id(), plan.code(), plan.description(), plan.price(),
                plan.duration(), plan.durationUnit().name(), tierBenefits);
    }

    private TierDto toTierDto(MembershipTier tier) {
        List<TierCriteriaDto> criteria = tiers.criteriaFor(tier.id()).stream().map(this::toCriteriaDto).toList();
        List<BenefitDto> benefits = new ArrayList<>();
        for (PlanTierBenefit b : this.benefits.forTier(tier.id())) {
            if (benefits.stream().noneMatch(x -> x.code().equals(b.benefitCode()))) {
                benefits.add(new BenefitDto(b.benefitCode(), b.benefitDescription(), null));
            }
        }
        return new TierDto(tier.id(), tier.code(), tier.description(), tier.level(), criteria, benefits);
    }

    private TierCriteriaDto toCriteriaDto(TierCriteria c) {
        return new TierCriteriaDto(c.criteriaType().name(), c.thresholdValue(), c.thresholdText(),
                c.window(), c.windowUnit() == null ? null : c.windowUnit().name());
    }

    private List<BenefitDto> toBenefitDtos(List<PlanTierBenefit> mappings) {
        return mappings.stream().map(this::toBenefitDto).toList();
    }

    private BenefitDto toBenefitDto(PlanTierBenefit mapping) {
        return new BenefitDto(mapping.benefitCode(), mapping.benefitDescription(),
                com.firstclub.membership.util.Json.parse(mapping.valueJson()));
    }
}
