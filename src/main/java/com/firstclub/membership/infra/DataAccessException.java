package com.firstclub.membership.infra;

import java.sql.SQLException;

public final class DataAccessException extends RuntimeException {

    public DataAccessException(SQLException cause) {
        super(cause);
    }

    public boolean isDuplicateKey() {
        return getCause() instanceof SQLException se && "23505".equals(se.getSQLState());
    }
}
