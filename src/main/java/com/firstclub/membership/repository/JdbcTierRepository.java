package com.firstclub.membership.repository;

import com.firstclub.membership.entity.CriteriaType;
import com.firstclub.membership.entity.MembershipTier;
import com.firstclub.membership.entity.PlanUnit;
import com.firstclub.membership.entity.TierCriteria;
import com.firstclub.membership.infra.JdbcTemplate;
import com.firstclub.membership.infra.RowMapper;

import java.util.List;
import java.util.Optional;

public final class JdbcTierRepository implements TierRepository {

    private final JdbcTemplate jdbc;

    public JdbcTierRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<MembershipTier> TIER_MAPPER = rs -> new MembershipTier(
            rs.getLong("id"),
            rs.getString("code"),
            rs.getString("description"),
            rs.getInt("level"),
            rs.getTimestamp("created_at").toLocalDateTime());

    private static final RowMapper<TierCriteria> CRITERIA_MAPPER = rs -> new TierCriteria(
            rs.getLong("id"),
            rs.getLong("tier_id"),
            CriteriaType.valueOf(rs.getString("criteria_type")),
            rs.getBigDecimal("threshold_value"),
            rs.getString("threshold_text"),
            rs.getObject("window") == null ? null : rs.getInt("window"),
            rs.getString("window_unit") == null ? null : PlanUnit.valueOf(rs.getString("window_unit")));

    @Override
    public List<MembershipTier> findAllByLevelDesc() {
        return jdbc.query("SELECT * FROM membership_tier ORDER BY level DESC", TIER_MAPPER);
    }

    @Override
    public List<MembershipTier> findAllByLevelAsc() {
        return jdbc.query("SELECT * FROM membership_tier ORDER BY level ASC", TIER_MAPPER);
    }

    @Override
    public Optional<MembershipTier> findById(long id) {
        return jdbc.query("SELECT * FROM membership_tier WHERE id = ?", TIER_MAPPER, id).stream().findFirst();
    }

    @Override
    public Optional<MembershipTier> findByLevel(int level) {
        return jdbc.query("SELECT * FROM membership_tier WHERE level = ?", TIER_MAPPER, level).stream().findFirst();
    }

    @Override
    public List<TierCriteria> criteriaFor(long tierId) {
        return jdbc.query("SELECT * FROM tier_criteria WHERE tier_id = ?", CRITERIA_MAPPER, tierId);
    }
}
