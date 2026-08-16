package com.firstclub.membership.tier;

import com.firstclub.membership.entity.PlanUnit;
import com.firstclub.membership.entity.TierCriteria;

import java.time.Duration;
import java.time.LocalDateTime;

public final class Windows {

    private Windows() {
    }

    public static LocalDateTime cutoff(TierCriteria criteria, LocalDateTime now) {
        return now.minus(window(criteria));
    }

    public static Duration window(TierCriteria criteria) {
        return criteria.windowUnit() == PlanUnit.SECONDS
                ? Duration.ofSeconds(criteria.window())
                : Duration.ofDays(criteria.window());
    }
}
