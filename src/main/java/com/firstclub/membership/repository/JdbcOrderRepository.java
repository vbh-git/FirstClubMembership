package com.firstclub.membership.repository;

import com.firstclub.membership.entity.Order;
import com.firstclub.membership.entity.OrderStatus;
import com.firstclub.membership.infra.JdbcTemplate;
import com.firstclub.membership.infra.RowMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public final class JdbcOrderRepository implements OrderRepository {

    private final JdbcTemplate jdbc;

    public JdbcOrderRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<Order> MAPPER = rs -> new Order(
            rs.getLong("id"),
            rs.getLong("user_id"),
            rs.getBigDecimal("total_amount"),
            OrderStatus.valueOf(rs.getString("status")),
            rs.getString("idempotency_key"),
            rs.getTimestamp("order_date").toLocalDateTime());

    @Override
    public Optional<Long> insert(long userId, BigDecimal totalAmount, OrderStatus status, String idempotencyKey) {
        return jdbc.insertReturningKey("""
                INSERT INTO orders (user_id, total_amount, status, idempotency_key, order_date)
                VALUES (?, ?, ?, ?, ?)
                """, userId, totalAmount, status.name(), idempotencyKey, LocalDateTime.now());
    }

    @Override
    public Optional<Order> findById(long id) {
        return jdbc.query("SELECT * FROM orders WHERE id = ?", MAPPER, id).stream().findFirst();
    }

    @Override
    public Optional<Order> findByKey(String idempotencyKey) {
        return jdbc.query("SELECT * FROM orders WHERE idempotency_key = ?", MAPPER, idempotencyKey)
                .stream().findFirst();
    }

    @Override
    public List<Order> findAllByUser(long userId) {
        return jdbc.query("SELECT * FROM orders WHERE user_id = ? ORDER BY order_date DESC, id DESC", MAPPER, userId);
    }
}
