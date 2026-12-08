package accesscontrol;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * The demo you run from the command line. Four steps:
 *
 *   1. create the two demo users if they are not in the database yet
 *   2. log in as each of them (and once with a wrong password)
 *   3. ask "can this user open this database?" for a few combinations
 *   4. print the audit log
 *
 * Everything it does is in the other classes, so this file reads like a script.
 */
public class Main {

    public static void main(String[] args) throws SQLException {
        try (Connection conn = Db.connect()) {
            System.out.println("Connected to " + conn.getMetaData().getURL());
            System.out.println();

            System.out.println("Step 1 - create the demo users (skipped if they already exist)");
            UserRepository.createIfMissing(conn, "amina", "amina-pass", "admin");
            UserRepository.createIfMissing(conn, "omar", "omar-pass", "analyst");
            System.out.println("  amina / amina-pass  role: admin");
            System.out.println("  omar  / omar-pass   role: analyst");
            System.out.println();

            System.out.println("Step 2 - log in");
            User amina = login(conn, "amina", "amina-pass");
            login(conn, "amina", "not-my-password");
            User omar = login(conn, "omar", "omar-pass");
            System.out.println();

            System.out.println("Step 3 - access checks");
            checkAccess(conn, amina, "payroll_db");
            checkAccess(conn, omar, "payroll_db");
            checkAccess(conn, omar, "reports_db");
            System.out.println();

            System.out.println("Step 4 - the audit log (newest first)");
            AuditLog.printRecent(conn, 20);
        }
    }

    /** Logs one person in and writes the attempt to the audit log. */
    private static User login(Connection conn, String username, String password) throws SQLException {
        User user = AuthService.login(conn, username, password);
        if (user == null) {
            AuditLog.recordLogin(conn, username, false, "wrong username or password");
            System.out.println("  login " + username + " -> DENIED (wrong username or password)");
        } else {
            AuditLog.recordLogin(conn, username, true, "role " + user.roleName);
            System.out.println("  login " + username + " -> OK (role: " + user.roleName + ")");
        }
        return user;
    }

    /** Asks the permission question and writes the answer to the audit log. */
    private static void checkAccess(Connection conn, User user, String databaseName) throws SQLException {
        boolean allowed = PermissionChecker.canAccess(conn, user, databaseName);
        AuditLog.recordAccess(conn, user.username, databaseName, allowed);
        String outcome = allowed ? "ACCESS GRANTED" : "ACCESS DENIED";
        System.out.println("  " + user.username + " asks for " + databaseName + " -> " + outcome);
    }
}
