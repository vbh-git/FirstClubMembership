package com.firstclub.membership.service;

import com.firstclub.membership.dto.MembershipDto;
import com.firstclub.membership.dto.SubscribeRequest;
import com.firstclub.membership.dto.TierChangeRequest;
import com.firstclub.membership.entity.Membership;
import com.firstclub.membership.entity.MembershipPlan;
import com.firstclub.membership.entity.MembershipStatus;
import com.firstclub.membership.entity.MembershipTier;
import com.firstclub.membership.entity.Order;
import com.firstclub.membership.entity.PlanUnit;
import com.firstclub.membership.entity.User;
import com.firstclub.membership.exception.ConflictException;
import com.firstclub.membership.exception.ForbiddenException;
import com.firstclub.membership.exception.NotFoundException;
import com.firstclub.membership.exception.ValidationException;
import com.firstclub.membership.infra.DataAccessException;
import com.firstclub.membership.infra.TransactionTemplate;
import com.firstclub.membership.repository.MembershipRepository;
import com.firstclub.membership.repository.OrderRepository;
import com.firstclub.membership.repository.PlanRepository;
import com.firstclub.membership.repository.TierRepository;
import com.firstclub.membership.repository.UserRepository;
import com.firstclub.membership.tier.TierEvaluationResult;
import com.firstclub.membership.tier.TierEvaluator;
import com.firstclub.membership.validator.SubscribeValidator;
import com.firstclub.membership.validator.TierChangeValidator;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

public final class MembershipService {

    private final MembershipRepository memberships;
    private final UserRepository users;
    private final PlanRepository plans;
    private final TierRepository tiers;
    private final OrderRepository orders;
    private final TierEvaluator tierEvaluator;
    private final TierService tierService;
    private final SubscribeValidator subscribeValidator;
    private final TierChangeValidator tierChangeValidator;
    private final TransactionTemplate tx;

    public MembershipService(MembershipRepository memberships, UserRepository users, PlanRepository plans,
                             TierRepository tiers, OrderRepository orders, TierEvaluator tierEvaluator,
                             TierService tierService, SubscribeValidator subscribeValidator,
                             TierChangeValidator tierChangeValidator, TransactionTemplate tx) {
        this.memberships = memberships;
        this.users = users;
        this.plans = plans;
        this.tiers = tiers;
        this.orders = orders;
        this.tierEvaluator = tierEvaluator;
        this.tierService = tierService;
        this.subscribeValidator = subscribeValidator;
        this.tierChangeValidator = tierChangeValidator;
        this.tx = tx;
    }

    public MembershipDto subscribe(SubscribeRequest request, String idempotencyKey) {
        requireKey(idempotencyKey);
        if (request.userId() == null) {
            throw new ValidationException("userId is required");
        }
        Optional<Membership> replay = tx.execute(() -> memberships.findByKey(idempotencyKey));
        if (replay.isPresent()) {
            return toDto(replay.get());
        }
        try {
            return tx.execute(() -> {
                users.lock(request.userId());
                Optional<Membership> replayUnderLock = memberships.findByKey(idempotencyKey);
                if (replayUnderLock.isPresent()) {
                    return toDto(replayUnderLock.get());
                }
                subscribeValidator.validate(request);
                User user = users.findById(request.userId()).orElseThrow();
                MembershipPlan plan = plans.findById(request.planId()).orElseThrow();
                MembershipTier tier = startingTier(user, request.tierId());
                LocalDateTime now = LocalDateTime.now();
                LocalDateTime end = durationAhead(plan, now);
                Long id = memberships.insert(user.id(), plan.id(), tier.id(), MembershipStatus.ACTIVE,
                        now, end, idempotencyKey)
                        .orElseThrow(() -> new IllegalStateException("Failed to subscribe"));
                return toDto(memberships.findById(id).orElseThrow());
            });
        } catch (DataAccessException e) {
            if (e.isDuplicateKey()) {
                return tx.execute(() -> toDto(memberships.findByKey(idempotencyKey)
                        .orElseThrow(() -> new ConflictException("Concurrent subscribe; please retry"))));
            }
            throw e;
        }
    }

    public MembershipDto changeTier(long membershipId, TierChangeRequest request) {
        return tx.execute(() -> {
            tierChangeValidator.validate(request);
            Membership membership = memberships.findById(membershipId)
                    .orElseThrow(() -> new NotFoundException("Membership not found: " + membershipId));
            if (membership.status() != MembershipStatus.ACTIVE) {
                throw new ForbiddenException("Membership is not active (status=" + membership.status() + ")");
            }
            MembershipTier current = tiers.findById(membership.tierId()).orElseThrow();
            MembershipTier target = tiers.findById(request.tierId()).orElseThrow();
            if (target.level() == current.level()) {
                return toDto(membership);
            }
            if (target.level() > current.level()) {
                requireEligible(membership, target);
            }
            tierService.applyTier(membership, target);
            return toDto(memberships.findById(membershipId).orElseThrow());
        });
    }

    public MembershipDto cancel(long membershipId) {
        return tx.execute(() -> {
            Membership membership = memberships.findById(membershipId)
                    .orElseThrow(() -> new NotFoundException("Membership not found: " + membershipId));
            if (membership.status() == MembershipStatus.CANCELLED) {
                return toDto(membership);
            }
            if (membership.status() != MembershipStatus.ACTIVE) {
                throw new ForbiddenException("Only active memberships can be cancelled (status=" + membership.status() + ")");
            }
            int updated = memberships.cancel(membershipId, membership.version());
            if (updated == 0) {
                Membership fresh = memberships.findById(membershipId).orElseThrow();
                if (fresh.status() == MembershipStatus.CANCELLED) {
                    return toDto(fresh);
                }
                throw new ConflictException("Membership changed concurrently; retry the request");
            }
            return toDto(memberships.findById(membershipId).orElseThrow());
        });
    }

    public MembershipDto currentForUser(long userId) {
        return tx.execute(() -> {
            users.findById(userId).orElseThrow(() -> new NotFoundException("User not found: " + userId));
            List<Membership> all = memberships.findAllByUser(userId);
            if (all.isEmpty()) {
                throw new NotFoundException("User has no memberships yet");
            }
            return toDto(all.get(0));
        });
    }

    private void requireEligible(Membership membership, MembershipTier target) {
        User user = users.findById(membership.userId()).orElseThrow();
        List<Order> userOrders = orders.findAllByUser(user.id());
        TierEvaluationResult result = tierEvaluator.evaluate(user, userOrders);
        if (!result.satisfied() || result.tier().level() < target.level()) {
            String highest = result.satisfied() ? result.tier().code() : "SILVER";
            throw new ValidationException("User is not eligible for tier " + target.code()
                    + "; highest eligible tier is " + highest);
        }
    }

    private MembershipTier startingTier(User user, Long requestedTierId) {
        if (requestedTierId != null) {
            return tiers.findById(requestedTierId).orElseThrow();
        }
        return tierEvaluator.evaluate(user, orders.findAllByUser(user.id())).tier();
    }

    private LocalDateTime durationAhead(MembershipPlan plan, LocalDateTime from) {
        return plan.durationUnit() == PlanUnit.SECONDS
                ? from.plus(plan.duration(), ChronoUnit.SECONDS)
                : from.plus(plan.duration(), ChronoUnit.DAYS);
    }

    private void requireKey(String key) {
        if (key == null || key.isBlank()) {
            throw new ValidationException("Idempotency-Key header is required");
        }
        if (key.length() > 64) {
            throw new ValidationException("Idempotency-Key must be at most 64 characters");
        }
    }

    private MembershipDto toDto(Membership m) {
        String planCode = plans.findById(m.planId()).map(MembershipPlan::code).orElse("?");
        String tierCode = tiers.findById(m.tierId()).map(MembershipTier::code).orElse("?");
        java.math.BigDecimal price = plans.findById(m.planId()).map(MembershipPlan::price).orElse(null);
        return new MembershipDto(m.id(), m.userId(), planCode, tierCode, m.status().name(),
                m.startDate(), m.endDate(), price);
    }
}
