package com.firstclub.membership.tier;

import com.firstclub.membership.entity.Order;
import com.firstclub.membership.entity.TierCriteria;
import com.firstclub.membership.entity.User;

import java.time.LocalDateTime;
import java.util.List;

public record TierContext(User user, List<Order> orders, List<TierCriteria> criteria, LocalDateTime now) {

    public TierCriteria criteriaFor(com.firstclub.membership.entity.CriteriaType type) {
        return criteria.stream()
                .filter(c -> c.criteriaType() == type)
                .findFirst()
                .orElseThrow();
    }
}
