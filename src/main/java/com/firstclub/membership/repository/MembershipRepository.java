package com.firstclub.membership.repository;

import com.firstclub.membership.entity.Membership;
import com.firstclub.membership.entity.MembershipStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface MembershipRepository {

    Optional<Long> insert(long userId, long planId, long tierId, MembershipStatus status,
                          LocalDateTime startDate, LocalDateTime endDate, String idempotencyKey);

    Optional<Membership> findById(long id);

    Optional<Membership> findByKey(String idempotencyKey);

    Optional<Membership> findActiveByUser(long userId);

    List<Membership> findAllByUser(long userId);

    List<Membership> findAllActive();

    int updateTier(long id, long tierId, long expectedVersion);

    int updateTierByStatus(long id, long tierId, MembershipStatus status, long expectedVersion);

    int cancel(long id, long expectedVersion);

    int expireOverdue(LocalDateTime now);
}
