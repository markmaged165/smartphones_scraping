package accesscontrol;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * The access decision: can this user open this database?
 *
 * The user does not hold permissions directly. The user has a role, and the
 * role is linked to permissions in the role_permissions table:
 *
 *   users.role_id -> roles.id -> role_permissions -> permissions.id
 *
 * So "canAccess" is really "does the user's role have a permission with this name".
 */
public class PermissionChecker {

    public static boolean canAccess(Connection conn, User user, String databaseName) throws SQLException {
        String sql = "SELECT 1 " +
                     "FROM role_permissions rp " +
                     "JOIN permissions p ON p.id = rp.permission_id " +
                     "WHERE rp.role_id = ? AND p.name = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, user.roleId);
            ps.setString(2, databaseName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();        // a row came back, so the permission is there
            }
        }
    }
}
