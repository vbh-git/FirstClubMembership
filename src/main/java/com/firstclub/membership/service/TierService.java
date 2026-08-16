package com.firstclub.membership.service;

import com.firstclub.membership.dto.EvaluationDto;
import com.firstclub.membership.entity.Membership;
import com.firstclub.membership.entity.MembershipStatus;
import com.firstclub.membership.entity.MembershipTier;
import com.firstclub.membership.entity.Order;
import com.firstclub.membership.entity.User;
import com.firstclub.membership.exception.ConflictException;
import com.firstclub.membership.exception.NotFoundException;
import com.firstclub.membership.infra.TransactionTemplate;
import com.firstclub.membership.repository.MembershipRepository;
import com.firstclub.membership.repository.OrderRepository;
import com.firstclub.membership.repository.TierRepository;
import com.firstclub.membership.repository.UserRepository;
import com.firstclub.membership.tier.TierEvaluationResult;
import com.firstclub.membership.tier.TierEvaluator;

import java.util.List;

public final class TierService {

    private final TierRepository tiers;
    private final UserRepository users;
    private final OrderRepository orders;
    private final MembershipRepository memberships;
    private final TierEvaluator tierEvaluator;
    private final TransactionTemplate tx;

    public TierService(TierRepository tiers, UserRepository users, OrderRepository orders,
                       MembershipRepository memberships, TierEvaluator tierEvaluator, TransactionTemplate tx) {
        this.tiers = tiers;
        this.users = users;
        this.orders = orders;
        this.memberships = memberships;
        this.tierEvaluator = tierEvaluator;
        this.tx = tx;
    }

    public EvaluationDto evaluate(long userId) {
        return tx.execute(() -> {
            User user = users.findById(userId).orElseThrow(() -> new NotFoundException("User not found: " + userId));
            Membership membership = memberships.findActiveByUser(userId)
                    .orElseThrow(() -> new ConflictException("User has no active membership"));
            return evaluateAndApplyUpgrade(user, membership);
        });
    }

    public EvaluationDto evaluateAndApplyUpgrade(long userId) {
        return tx.execute(() -> {
            User user = users.findById(userId).orElse(null);
            Membership membership = memberships.findActiveByUser(userId).orElse(null);
            if (user == null || membership == null) {
                return null;
            }
            return evaluateAndApplyUpgrade(user, membership);
        });
    }

    public EvaluationDto evaluateAndApplyUpgrade(User user, Membership membership) {
        List<Order> userOrders = orders.findAllByUser(user.id());
        TierEvaluationResult result = tierEvaluator.evaluate(user, userOrders);
        MembershipTier current = tiers.findById(membership.tierId())
                .orElseThrow(() -> new IllegalStateException("Membership has an unknown tier"));
        boolean upgraded = false;
        if (result.satisfied() && result.tier().level() > current.level()) {
            applyTier(membership, result.tier());
            upgraded = true;
        }
        return new EvaluationDto(user.id(),
                result.satisfied() ? result.tier().code() : null,
                current.code(),
                result.reason(),
                upgraded);
    }

    public void applyTier(Membership membership, MembershipTier target) {
        int updated = memberships.updateTierByStatus(membership.id(), target.id(), MembershipStatus.ACTIVE, membership.version());
        if (updated == 0) {
            throw new ConflictException("Membership changed concurrently; retry the request");
        }
    }
}
