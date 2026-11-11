package parking.model;

import java.io.Serializable;

public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String username;
    private final String displayName;
    private final Role role;
    private final String salt;
    private final String passwordHash;

    public User(String username, String displayName, Role role, String salt, String passwordHash) {
        this.username = username;
        this.displayName = displayName;
        this.role = role;
        this.salt = salt;
        this.passwordHash = passwordHash;
    }

    public String getUsername() {
        return username;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Role getRole() {
        return role;
    }

    public String getSalt() {
        return salt;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public boolean isSupervisor() {
        return role == Role.SUPERVISOR;
    }
}
