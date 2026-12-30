package com.claimit.user;

import java.util.List;
import org.springframework.security.core.userdetails.User;

/** The person who is logged in. Carries the id, so each query can be limited to that person. */
public class LoggedInUser extends User {

    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String name;
    private final int loginVersion;

    public LoggedInUser(AppUser user, boolean mayLogIn) {
        super(user.getEmail(), user.getPasswordHash(), mayLogIn, true, true, true, List.of());
        this.id = user.getId();
        this.name = user.getName();
        this.loginVersion = user.getLoginVersion();
    }

    public Long getId() {
        return id;
    }

    /** False when the account was paused or deleted, or the password changed, after this person logged in. */
    public boolean isStillValid(AppUser account) {
        return account.getAccountStatus() == AccountStatus.ACTIVE && account.getLoginVersion() == loginVersion;
    }

    public String getName() {
        return name;
    }
}
