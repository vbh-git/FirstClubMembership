package com.firstclub.membership.repository;

import com.firstclub.membership.entity.PlanTierBenefit;
import com.firstclub.membership.infra.JdbcTemplate;
import com.firstclub.membership.infra.RowMapper;

import java.util.List;

public final class JdbcBenefitRepository implements BenefitRepository {

    private final JdbcTemplate jdbc;

    public JdbcBenefitRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<PlanTierBenefit> MAPPER = rs -> new PlanTierBenefit(
            rs.getLong("plan_id"),
            rs.getLong("tier_id"),
            rs.getString("benefit_code"),
            rs.getString("benefit_desc"),
            rs.getString("config"));

    @Override
    public List<PlanTierBenefit> forPlanTier(long planId, long tierId) {
        return jdbc.query("""
                SELECT ptb.plan_id, ptb.tier_id, b.code AS benefit_code, b.description AS benefit_desc, ptb.config
                FROM plan_tier_benefit ptb
                JOIN benefit b ON b.id = ptb.benefit_id
                WHERE ptb.plan_id = ? AND ptb.tier_id = ?
                ORDER BY b.id
                """, MAPPER, planId, tierId);
    }

    @Override
    public List<PlanTierBenefit> forTier(long tierId) {
        return jdbc.query("""
                SELECT ptb.plan_id, ptb.tier_id, b.code AS benefit_code, b.description AS benefit_desc, ptb.config
                FROM plan_tier_benefit ptb
                JOIN benefit b ON b.id = ptb.benefit_id
                WHERE ptb.tier_id = ?
                ORDER BY b.id
                """, MAPPER, tierId);
    }
}
