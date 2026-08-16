package com.firstclub.membership.repository;

import com.firstclub.membership.entity.MembershipPlan;

import java.util.List;
import java.util.Optional;

public interface PlanRepository {

    List<MembershipPlan> findAllActive();

    Optional<MembershipPlan> findById(long id);
}
