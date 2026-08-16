package com.firstclub.membership.infra;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcTemplate {

    private final JdbcTransactionTemplate tx;

    public JdbcTemplate(JdbcTransactionTemplate tx) {
        this.tx = tx;
    }

    public <T> List<T> query(String sql, RowMapper<T> mapper, Object... params) {
        Connection connection = tx.connection();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapper.map(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new DataAccessException(e);
        } finally {
            tx.release(connection);
        }
    }

    public Optional<Long> insertReturningKey(String sql, Object... params) {
        Connection connection = tx.connection();
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, params);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return Optional.of(keys.getLong(1));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DataAccessException(e);
        } finally {
            tx.release(connection);
        }
    }

    public int update(String sql, Object... params) {
        Connection connection = tx.connection();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException(e);
        } finally {
            tx.release(connection);
        }
    }

    private void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object param = params[i];
            if (param instanceof LocalDateTime dateTime) {
                ps.setTimestamp(i + 1, Timestamp.valueOf(dateTime));
            } else {
                ps.setObject(i + 1, param);
            }
        }
    }
}
