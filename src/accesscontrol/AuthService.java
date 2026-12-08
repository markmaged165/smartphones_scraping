package accesscontrol;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * The login check, in one place.
 *
 * Find the stored hash for the username, hash the password the person typed
 * with the same salt, and compare. Same result means the password was right.
 */
public class AuthService {

    /** Returns the user when the password is correct, or null when it is not. */
    public static User login(Connection conn, String username, String password) throws SQLException {
        String storedHash = UserRepository.findPasswordHash(conn, username);
        if (storedHash == null) {
            return null;                 // no such user
        }
        if (!PasswordHasher.verify(password, storedHash)) {
            return null;                 // wrong password
        }
        return UserRepository.findByUsername(conn, username);
    }
}
