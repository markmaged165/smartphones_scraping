package accesscontrol;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Opens the connection to PostgreSQL.
 *
 * The details come from environment variables, and fall back to the values a
 * normal local PostgreSQL install uses. So on most machines you change nothing.
 */
public class Db {

    private static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/access_control";
    private static final String DEFAULT_USER = "postgres";
    private static final String DEFAULT_PASSWORD = "postgres";

    public static Connection connect() throws SQLException {
        String url = env("DB_URL", DEFAULT_URL);
        String user = env("DB_USER", DEFAULT_USER);
        String password = env("DB_PASSWORD", DEFAULT_PASSWORD);
        return DriverManager.getConnection(url, user, password);
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return value;
    }
}
