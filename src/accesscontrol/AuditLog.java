package accesscontrol;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Writes to, and reads from, the audit_log table.
 *
 * Every login attempt and every access decision goes through here, so there is
 * a record of what happened even when the answer was "no".
 */
public class AuditLog {

    /** Records one login attempt. */
    public static void recordLogin(Connection conn, String username, boolean success, String detail) throws SQLException {
        insert(conn, username, "LOGIN", detail, success);
    }

    /** Records one "can this user open this database" decision. */
    public static void recordAccess(Connection conn, String username, String databaseName, boolean granted) throws SQLException {
        insert(conn, username, "ACCESS", databaseName, granted);
    }

    private static void insert(Connection conn, String username, String action, String detail, boolean success) throws SQLException {
        String sql = "INSERT INTO audit_log (username, action, detail, success) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, action);
            ps.setString(3, detail);
            ps.setBoolean(4, success);
            ps.executeUpdate();
        }
    }

    /** Prints the newest rows first. */
    public static void printRecent(Connection conn, int limit) throws SQLException {
        String sql = "SELECT happened_at, username, action, detail, success " +
                     "FROM audit_log ORDER BY id DESC LIMIT ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                System.out.printf("  %-19s %-8s %-7s %-26s %s%n", "when", "user", "action", "detail", "result");
                while (rs.next()) {
                    // %tF is the date, %tT is the time, so: 2026-12-08 16:40:15
                    String when = String.format("%1$tF %1$tT", rs.getTimestamp("happened_at"));
                    System.out.printf("  %-19s %-8s %-7s %-26s %s%n",
                            when,
                            rs.getString("username"),
                            rs.getString("action"),
                            rs.getString("detail"),
                            rs.getBoolean("success") ? "allowed" : "denied");
                }
            }
        }
    }
}
