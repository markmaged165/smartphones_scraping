package accesscontrol;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Reads and writes the users table. */
public class UserRepository {

    /** Inserts a user with a freshly hashed password, unless that name already exists. */
    public static void createIfMissing(Connection conn, String username, String password, String roleName) throws SQLException {
        if (findByUsername(conn, username) != null) {
            return;
        }
        String sql = "INSERT INTO users (username, password_hash, role_id) " +
                     "SELECT ?, ?, id FROM roles WHERE name = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, PasswordHasher.hash(password));
            ps.setString(3, roleName);
            ps.executeUpdate();
        }
    }

    /** Returns the user with this username, or null if there is no such user. */
    public static User findByUsername(Connection conn, String username) throws SQLException {
        String sql = "SELECT u.id, u.username, u.role_id, r.name AS role_name " +
                     "FROM users u JOIN roles r ON r.id = u.role_id " +
                     "WHERE u.username = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new User(
                        rs.getInt("id"),
                        rs.getString("username"),
                        rs.getInt("role_id"),
                        rs.getString("role_name"));
            }
        }
    }

    /** Returns the stored password hash for this user, or null if there is no such user. */
    public static String findPasswordHash(Connection conn, String username) throws SQLException {
        String sql = "SELECT password_hash FROM users WHERE username = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return rs.getString("password_hash");
            }
        }
    }
}
