package com.firstclub.membership.validator;

import com.firstclub.membership.dto.SubscribeRequest;
import com.firstclub.membership.entity.Membership;
import com.firstclub.membership.entity.MembershipPlan;
import com.firstclub.membership.entity.MembershipTier;
import com.firstclub.membership.entity.Order;
import com.firstclub.membership.entity.User;
import com.firstclub.membership.exception.ConflictException;
import com.firstclub.membership.exception.NotFoundException;
import com.firstclub.membership.exception.ValidationException;
import com.firstclub.membership.repository.MembershipRepository;
import com.firstclub.membership.repository.OrderRepository;
import com.firstclub.membership.repository.PlanRepository;
import com.firstclub.membership.repository.TierRepository;
import com.firstclub.membership.repository.UserRepository;
import com.firstclub.membership.tier.TierEvaluationResult;
import com.firstclub.membership.tier.TierEvaluator;

public final class SubscribeValidator implements Validator<SubscribeRequest> {

    private final UserRepository users;
    private final PlanRepository plans;
    private final TierRepository tiers;
    private final MembershipRepository memberships;
    private final OrderRepository orders;
    private final TierEvaluator tierEvaluator;

    public SubscribeValidator(UserRepository users, PlanRepository plans, TierRepository tiers,
                              MembershipRepository memberships, OrderRepository orders, TierEvaluator tierEvaluator) {
        this.users = users;
        this.plans = plans;
        this.tiers = tiers;
        this.memberships = memberships;
        this.orders = orders;
        this.tierEvaluator = tierEvaluator;
    }

    @Override
    public void validate(SubscribeRequest request) {
        if (request.userId() == null) {
            throw new ValidationException("userId is required");
        }
        if (request.planId() == null) {
            throw new ValidationException("planId is required");
        }
        User user = users.findById(request.userId())
                .orElseThrow(() -> new NotFoundException("User not found: " + request.userId()));
        MembershipPlan plan = plans.findById(request.planId())
                .orElseThrow(() -> new NotFoundException("Plan not found: " + request.planId()));
        if (!plan.active()) {
            throw new ValidationException("Plan is not active: " + plan.code());
        }
        if (request.tierId() != null) {
            MembershipTier tier = tiers.findById(request.tierId())
                    .orElseThrow(() -> new NotFoundException("Tier not found: " + request.tierId()));
            requireEligible(user, tier);
        }
        Membership active = memberships.findActiveByUser(request.userId()).orElse(null);
        if (active != null) {
            throw new ConflictException("User already has an active membership: " + active.id());
        }
    }

    private void requireEligible(User user, MembershipTier tier) {
        if (tier.level() <= 1) {
            return;
        }
        TierEvaluationResult result = tierEvaluator.evaluate(user, orders.findAllByUser(user.id()));
        if (!result.satisfied() || result.tier().level() < tier.level()) {
            String highest = result.satisfied() ? result.tier().code() : "SILVER";
            throw new ValidationException("User is not eligible for tier " + tier.code()
                    + "; highest eligible tier is " + highest);
        }
    }
}
