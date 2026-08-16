package com.firstclub.membership.repository;

import com.firstclub.membership.entity.MembershipPlan;
import com.firstclub.membership.entity.PlanUnit;
import com.firstclub.membership.infra.JdbcTemplate;
import com.firstclub.membership.infra.RowMapper;

import java.util.List;
import java.util.Optional;

public final class JdbcPlanRepository implements PlanRepository {

    private final JdbcTemplate jdbc;

    public JdbcPlanRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<MembershipPlan> MAPPER = rs -> new MembershipPlan(
            rs.getLong("id"),
            rs.getString("code"),
            rs.getString("description"),
            rs.getBigDecimal("price"),
            rs.getInt("duration"),
            PlanUnit.valueOf(rs.getString("duration_unit")),
            rs.getBoolean("active"),
            rs.getTimestamp("created_at").toLocalDateTime());

    @Override
    public List<MembershipPlan> findAllActive() {
        return jdbc.query("SELECT * FROM membership_plan WHERE active = TRUE ORDER BY id", MAPPER);
    }

    @Override
    public Optional<MembershipPlan> findById(long id) {
        return jdbc.query("SELECT * FROM membership_plan WHERE id = ?", MAPPER, id).stream().findFirst();
    }
}
