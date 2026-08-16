package com.firstclub.membership.tier;

import com.firstclub.membership.entity.CriteriaType;
import com.firstclub.membership.entity.MembershipTier;
import com.firstclub.membership.entity.Order;
import com.firstclub.membership.entity.TierCriteria;
import com.firstclub.membership.entity.User;
import com.firstclub.membership.repository.TierRepository;

import java.time.LocalDateTime;
import java.util.List;

public final class TierEvaluator {

    private final TierRepository tierRepository;
    private final List<TierCriterionEvaluator> evaluators;

    public TierEvaluator(TierRepository tierRepository, List<TierCriterionEvaluator> evaluators) {
        this.tierRepository = tierRepository;
        this.evaluators = List.copyOf(evaluators);
    }

    public TierEvaluationResult evaluate(User user, List<Order> orders) {
        List<MembershipTier> tiers = tierRepository.findAllByLevelDesc();
        if (tiers.isEmpty()) {
            return TierEvaluationResult.NONE;
        }
        LocalDateTime now = LocalDateTime.now();
        MembershipTier fallback = null;
        for (MembershipTier tier : tiers) {
            if (tier.level() == 1) {
                fallback = tier;
                continue;
            }
            List<TierCriteria> criteria = tierRepository.criteriaFor(tier.id());
            if (criteria.isEmpty()) {
                continue;
            }
            if (tierSatisfied(user, orders, criteria, now)) {
                return new TierEvaluationResult(tier, describe(tier, criteria, user, orders, now));
            }
        }
        return new TierEvaluationResult(fallback, fallback == null ? "No tier criteria satisfied" : "Base tier " + fallback.code());
    }

    private boolean tierSatisfied(User user, List<Order> orders, List<TierCriteria> criteria, LocalDateTime now) {
        TierContext context = new TierContext(user, orders, criteria, now);
        for (TierCriterionEvaluator evaluator : evaluators) {
            if (!criteria.stream().anyMatch(c -> c.criteriaType() == evaluator.type())) {
                continue;
            }
            if (evaluator.satisfied(context)) {
                return true;
            }
        }
        return false;
    }

    private String describe(MembershipTier tier, List<TierCriteria> criteria, User user, List<Order> orders, LocalDateTime now) {
        TierContext context = new TierContext(user, orders, criteria, now);
        StringBuilder sb = new StringBuilder("Reached ").append(tier.code()).append(" via: ");
        boolean first = true;
        for (TierCriterionEvaluator evaluator : evaluators) {
            if (criteria.stream().anyMatch(c -> c.criteriaType() == evaluator.type()) && evaluator.satisfied(context)) {
                if (!first) {
                    sb.append("; ");
                }
                sb.append(evaluator.type());
                first = false;
            }
        }
        return sb.toString();
    }
}
