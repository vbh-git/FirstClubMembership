package com.firstclub.membership.repository;

import com.firstclub.membership.entity.MembershipTier;
import com.firstclub.membership.entity.TierCriteria;

import java.util.List;
import java.util.Optional;

public interface TierRepository {

    List<MembershipTier> findAllByLevelDesc();

    List<MembershipTier> findAllByLevelAsc();

    Optional<MembershipTier> findById(long id);

    Optional<MembershipTier> findByLevel(int level);

    List<TierCriteria> criteriaFor(long tierId);
}
