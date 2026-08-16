package com.firstclub.membership.scheduler;

import com.firstclub.membership.entity.Membership;
import com.firstclub.membership.entity.MembershipStatus;
import com.firstclub.membership.entity.MembershipTier;
import com.firstclub.membership.entity.Order;
import com.firstclub.membership.entity.User;
import com.firstclub.membership.infra.TransactionTemplate;
import com.firstclub.membership.repository.MembershipRepository;
import com.firstclub.membership.repository.OrderRepository;
import com.firstclub.membership.repository.TierRepository;
import com.firstclub.membership.repository.UserRepository;
import com.firstclub.membership.tier.TierEvaluationResult;
import com.firstclub.membership.tier.TierEvaluator;

import java.util.List;

public final class TierMaintenanceJob implements Runnable {

    private final MembershipRepository memberships;
    private final UserRepository users;
    private final OrderRepository orders;
    private final TierRepository tiers;
    private final TierEvaluator tierEvaluator;
    private final TransactionTemplate tx;

    public TierMaintenanceJob(MembershipRepository memberships, UserRepository users, OrderRepository orders,
                              TierRepository tiers, TierEvaluator tierEvaluator, TransactionTemplate tx) {
        this.memberships = memberships;
        this.users = users;
        this.orders = orders;
        this.tiers = tiers;
        this.tierEvaluator = tierEvaluator;
        this.tx = tx;
    }

    @Override
    public void run() {
        try {
            tx.execute(() -> {
                for (Membership membership : memberships.findAllActive()) {
                    User user = users.findById(membership.userId()).orElse(null);
                    if (user == null) {
                        continue;
                    }
                    apply(membership, user);
                }
                return null;
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void apply(Membership membership, User user) {
        List<Order> userOrders = orders.findAllByUser(user.id());
        TierEvaluationResult result = tierEvaluator.evaluate(user, userOrders);
        MembershipTier current = tiers.findById(membership.tierId()).orElse(null);
        if (current == null || !result.satisfied()) {
            return;
        }
        if (result.tier().level() == current.level()) {
            return;
        }
        memberships.updateTierByStatus(membership.id(), result.tier().id(), MembershipStatus.ACTIVE, membership.version());
    }
}
