package com.firstclub.membership.service;

import com.firstclub.membership.dto.BenefitDto;
import com.firstclub.membership.entity.Membership;
import com.firstclub.membership.entity.MembershipStatus;
import com.firstclub.membership.entity.PlanTierBenefit;
import com.firstclub.membership.exception.ForbiddenException;
import com.firstclub.membership.exception.NotFoundException;
import com.firstclub.membership.infra.TransactionTemplate;
import com.firstclub.membership.repository.BenefitRepository;
import com.firstclub.membership.repository.MembershipRepository;

import java.util.List;

public final class BenefitService {

    private final MembershipRepository memberships;
    private final BenefitRepository benefits;
    private final TransactionTemplate tx;

    public BenefitService(MembershipRepository memberships, BenefitRepository benefits, TransactionTemplate tx) {
        this.memberships = memberships;
        this.benefits = benefits;
        this.tx = tx;
    }

    public List<BenefitDto> forMembership(long membershipId) {
        return tx.execute(() -> {
            Membership membership = memberships.findById(membershipId)
                    .orElseThrow(() -> new NotFoundException("Membership not found: " + membershipId));
            if (membership.status() != MembershipStatus.ACTIVE) {
                throw new ForbiddenException("Membership is not active (status=" + membership.status() + ")");
            }
            return benefits.forPlanTier(membership.planId(), membership.tierId()).stream()
                    .map(this::toDto)
                    .toList();
        });
    }

    private BenefitDto toDto(PlanTierBenefit mapping) {
        return new BenefitDto(mapping.benefitCode(), mapping.benefitDescription(),
                com.firstclub.membership.util.Json.parse(mapping.valueJson()));
    }
}
