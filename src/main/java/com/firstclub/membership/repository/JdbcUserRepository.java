package com.firstclub.membership.repository;

import com.firstclub.membership.entity.User;
import com.firstclub.membership.infra.JdbcTemplate;
import com.firstclub.membership.infra.RowMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public final class JdbcUserRepository implements UserRepository {

    private final JdbcTemplate jdbc;

    public JdbcUserRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<User> MAPPER = rs -> new User(
            rs.getLong("id"),
            rs.getString("name"),
            rs.getString("email"),
            rs.getString("cohort"),
            rs.getTimestamp("created_at").toLocalDateTime());

    @Override
    public Optional<Long> insert(String name, String email, String cohort) {
        return jdbc.insertReturningKey(
                "INSERT INTO users (name, email, cohort, created_at) VALUES (?, ?, ?, ?)",
                name, email, cohort, LocalDateTime.now());
    }

    @Override
    public Optional<User> findById(long id) {
        List<User> users = jdbc.query("SELECT * FROM users WHERE id = ?", MAPPER, id);
        return users.stream().findFirst();
    }

    @Override
    public void lock(long id) {
        jdbc.query("SELECT id FROM users WHERE id = ? FOR UPDATE", rs -> rs.getLong("id"), id);
    }
}
