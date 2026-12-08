package accesscontrol;

/** One row of the users table, as far as this demo needs it. */
public class User {

    public final int id;
    public final String username;
    public final int roleId;
    public final String roleName;

    public User(int id, String username, int roleId, String roleName) {
        this.id = id;
        this.username = username;
        this.roleId = roleId;
        this.roleName = roleName;
    }
}
