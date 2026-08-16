package com.firstclub.membership.repository;

import com.firstclub.membership.entity.Membership;
import com.firstclub.membership.entity.MembershipStatus;
import com.firstclub.membership.infra.JdbcTemplate;
import com.firstclub.membership.infra.RowMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public final class JdbcMembershipRepository implements MembershipRepository {

    private final JdbcTemplate jdbc;

    public JdbcMembershipRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<Membership> MAPPER = rs -> new Membership(
            rs.getLong("id"),
            rs.getLong("user_id"),
            rs.getLong("plan_id"),
            rs.getLong("tier_id"),
            MembershipStatus.valueOf(rs.getString("status")),
            rs.getTimestamp("start_date").toLocalDateTime(),
            rs.getTimestamp("end_date").toLocalDateTime(),
            rs.getString("idempotency_key"),
            rs.getLong("version"),
            rs.getTimestamp("created_at").toLocalDateTime(),
            rs.getTimestamp("updated_at").toLocalDateTime());

    @Override
    public Optional<Long> insert(long userId, long planId, long tierId, MembershipStatus status,
                                 LocalDateTime startDate, LocalDateTime endDate, String idempotencyKey) {
        return jdbc.insertReturningKey("""
                INSERT INTO memberships
                    (user_id, plan_id, tier_id, status, start_date, end_date, idempotency_key, version, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, 0, ?, ?)
                """, userId, planId, tierId, status.name(), startDate, endDate, idempotencyKey,
                LocalDateTime.now(), LocalDateTime.now());
    }

    @Override
    public Optional<Membership> findById(long id) {
        return jdbc.query("SELECT * FROM memberships WHERE id = ?", MAPPER, id).stream().findFirst();
    }

    @Override
    public Optional<Membership> findByKey(String idempotencyKey) {
        return jdbc.query("SELECT * FROM memberships WHERE idempotency_key = ?", MAPPER, idempotencyKey)
                .stream().findFirst();
    }

    @Override
    public Optional<Membership> findActiveByUser(long userId) {
        return jdbc.query("SELECT * FROM memberships WHERE user_id = ? AND status = 'ACTIVE'", MAPPER, userId)
                .stream().findFirst();
    }

    @Override
    public List<Membership> findAllByUser(long userId) {
        return jdbc.query("SELECT * FROM memberships WHERE user_id = ? ORDER BY id DESC", MAPPER, userId);
    }

    @Override
    public List<Membership> findAllActive() {
        return jdbc.query("SELECT * FROM memberships WHERE status = 'ACTIVE'", MAPPER);
    }

    @Override
    public int updateTier(long id, long tierId, long expectedVersion) {
        return jdbc.update("""
                UPDATE memberships SET tier_id = ?, version = version + 1, updated_at = ?
                WHERE id = ? AND version = ?
                """, tierId, LocalDateTime.now(), id, expectedVersion);
    }

    @Override
    public int updateTierByStatus(long id, long tierId, MembershipStatus status, long expectedVersion) {
        return jdbc.update("""
                UPDATE memberships SET tier_id = ?, version = version + 1, updated_at = ?
                WHERE id = ? AND status = ? AND version = ?
                """, tierId, LocalDateTime.now(), id, status.name(), expectedVersion);
    }

    @Override
    public int cancel(long id, long expectedVersion) {
        return jdbc.update("""
                UPDATE memberships SET status = 'CANCELLED', version = version + 1, updated_at = ?
                WHERE id = ? AND status = 'ACTIVE' AND version = ?
                """, LocalDateTime.now(), id, expectedVersion);
    }

    @Override
    public int expireOverdue(LocalDateTime now) {
        return jdbc.update("""
                UPDATE memberships SET status = 'EXPIRED', version = version + 1, updated_at = ?
                WHERE status = 'ACTIVE' AND end_date < ?
                """, now, now);
    }
}
