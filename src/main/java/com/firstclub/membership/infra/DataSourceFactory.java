package com.firstclub.membership.infra;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import javax.sql.DataSource;

public final class DataSourceFactory {

    public static final String JDBC_URL = "jdbc:h2:file:./data/firstclub;DB_CLOSE_DELAY=-1";
    public static final String USERNAME = "sa";
    public static final String PASSWORD = "";

    private DataSourceFactory() {
    }

    public static DataSource inMemory() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(System.getenv().getOrDefault("JDBC_URL", JDBC_URL));
        config.setUsername(USERNAME);
        config.setPassword(PASSWORD);
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(1);
        ensureParentDir(config.getJdbcUrl());
        try {
            return new HikariDataSource(config);
        } catch (com.zaxxer.hikari.pool.HikariPool.PoolInitializationException e) {
            throw new IllegalStateException("Database " + config.getJdbcUrl() + " is already in use by "
                    + "another running instance. Stop the other instance (ps aux | grep FirstClub; kill -TERM <pid>) "
                    + "and retry.", e);
        }
    }

    private static void ensureParentDir(String jdbcUrl) {
        if (!jdbcUrl.startsWith("jdbc:h2:file:")) {
            return;
        }
        String path = jdbcUrl.substring("jdbc:h2:file:".length());
        int params = path.indexOf(';');
        if (params >= 0) {
            path = path.substring(0, params);
        }
        try {
            java.nio.file.Path parent = java.nio.file.Paths.get(path).toAbsolutePath().getParent();
            if (parent != null) {
                java.nio.file.Files.createDirectories(parent);
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Cannot create DB directory for " + jdbcUrl, e);
        }
    }
}
