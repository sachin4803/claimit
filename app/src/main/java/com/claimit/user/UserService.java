package com.claimit.user;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService implements UserDetailsService {

    /** BCrypt cannot use more than 72 bytes of a password. */
    private static final int MAX_PASSWORD_BYTES = 72;

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;

    private final boolean mustConfirmEmail;

    public UserService(AppUserRepository users, PasswordEncoder passwordEncoder,
                       @Value("${claimit.confirm-email}") boolean mustConfirmEmail) {
        this.mustConfirmEmail = mustConfirmEmail;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    public boolean isEmailConfirmationNeeded() {
        return mustConfirmEmail;
    }

    private boolean mayLogIn(AppUser user) {
        return user.getAccountStatus() == AccountStatus.ACTIVE && (user.isEmailVerified() || !mustConfirmEmail);
    }

    /** Null when the password is fine. */
    public static String problemWith(String password) {
        if (password == null || password.length() < 8 || password.length() > 64) {
            return "Use 8 to 64 characters";
        }
        return isPasswordTooLong(password) ? "This password is too long" : null;
    }

    public static boolean isPasswordTooLong(String password) {
        return password != null && password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES;
    }

    /** Returns false if the email already has an account. */
    public boolean register(RegisterForm form) {
        String email = normalise(form.getEmail());
        if (users.existsByEmail(email)) {
            return false;
        }
        String phone = form.getPhone() == null || form.getPhone().isBlank() ? null : form.getPhone();
        AppUser user = new AppUser(form.getName().trim(), email, phone, passwordEncoder.encode(form.getPassword()));
        try {
            users.saveAndFlush(user);
            return true;
        } catch (DataIntegrityViolationException e) {
            // Two sign-ups with the same email arrived together; the database kept the first.
            return false;
        }
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        return users.findByEmail(normalise(email))
                .map(user -> new LoggedInUser(user, mayLogIn(user)))
                .orElseThrow(() -> new UsernameNotFoundException("No account for this email"));
    }

    public static String normalise(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
