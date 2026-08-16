package com.firstclub.membership.db;

import org.h2.tools.RunScript;

import javax.sql.DataSource;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;

public final class DbInitializer {

    private DbInitializer() {
    }

    public static void initialize(DataSource dataSource) {
        try (Connection connection = dataSource.getConnection()) {
            runScript(connection, "/schema.sql");
            if (isEmpty(connection)) {
                runScript(connection, "/data.sql");
            }
        } catch (Exception e) {
            throw new IllegalStateException("Failed to initialize database", e);
        }
    }

    private static boolean isEmpty(Connection connection) throws java.sql.SQLException {
        try (var statement = connection.createStatement();
             var resultSet = statement.executeQuery("SELECT COUNT(*) FROM membership_plan")) {
            resultSet.next();
            return resultSet.getLong(1) == 0;
        }
    }

    private static void runScript(Connection connection, String resource) {
        try (InputStreamReader reader = new InputStreamReader(
                DbInitializer.class.getResourceAsStream(resource), StandardCharsets.UTF_8)) {
            RunScript.execute(connection, reader);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to run script " + resource, e);
        }
    }
}
