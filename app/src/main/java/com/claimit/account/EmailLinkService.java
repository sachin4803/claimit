package com.claimit.account;

import com.claimit.account.EmailLink.Purpose;
import com.claimit.mail.Mail;
import com.claimit.user.AppUser;
import com.claimit.user.AppUserRepository;
import com.claimit.user.UserService;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Confirming an email address and choosing a new password, both through a link sent by email. */
@Service
public class EmailLinkService {

    private static final int CONFIRM_HOURS = 48;
    private static final int PASSWORD_HOURS = 1;

    private final EmailLinkRepository links;
    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher events;
    private final String baseUrl;
    /** Stops the forms from being used to flood someone's inbox. */
    private final AttemptLimit perEmail = new AttemptLimit(3, Duration.ofHours(1), Clock.systemUTC());

    public EmailLinkService(EmailLinkRepository links, AppUserRepository users, PasswordEncoder passwordEncoder,
                            ApplicationEventPublisher events, @Value("${claimit.base-url}") String baseUrl) {
        this.links = links;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.events = events;
        this.baseUrl = baseUrl;
    }

    /** Does nothing for an unknown address, and the page never says so. */
    @Transactional
    public void sendConfirmLink(String email) {
        find(email).filter(user -> !user.isEmailVerified()).ifPresent(user ->
                send(user, Purpose.CONFIRM_EMAIL, CONFIRM_HOURS, "/confirm-email", "please confirm your email",
                        "Use this link within 48 hours to confirm your email address:"));
    }

    @Transactional
    public void sendPasswordLink(String email) {
        find(email).ifPresent(user ->
                send(user, Purpose.NEW_PASSWORD, PASSWORD_HOURS, "/new-password", "choose a new password",
                        "Use this link within one hour to choose a new password."
                                + " If you did not ask for this, ignore this email:"));
    }

    private Optional<AppUser> find(String email) {
        String address = UserService.normalise(email);
        if (perEmail.isReached(address)) {
            return Optional.empty();
        }
        perEmail.add(address);
        return users.findByEmail(address);
    }

    private void send(AppUser user, Purpose purpose, int hours, String page, String subject, String text) {
        String secret = SecretLink.newSecret();
        links.deleteOf(user.getId(), purpose);
        links.save(new EmailLink(user.getId(), purpose, SecretLink.fingerprint(secret),
                LocalDateTime.now().plusHours(hours)));
        events.publishEvent(new Mail(user.getEmail(), "ClaimIt: " + subject,
                text + "\n\n" + baseUrl + page + "?secret=" + secret));
    }

    @Transactional
    public boolean confirmEmail(String secret) {
        Optional<AppUser> user = use(secret, Purpose.CONFIRM_EMAIL);
        user.ifPresent(AppUser::confirmEmail);
        return user.isPresent();
    }

    /** Also ends every open session of this account. */
    @Transactional
    public boolean changePassword(String secret, String newPassword) {
        Optional<AppUser> user = use(secret, Purpose.NEW_PASSWORD);
        user.ifPresent(account -> {
            account.changePassword(passwordEncoder.encode(newPassword));
            account.confirmEmail(); // the link proves that the address is theirs
        });
        return user.isPresent();
    }

    private Optional<AppUser> use(String secret, Purpose purpose) {
        Optional<EmailLink> link = links.findByFingerprintAndPurpose(SecretLink.fingerprint(secret), purpose)
                .filter(found -> !found.isExpired());
        link.ifPresent(links::delete);
        return link.flatMap(found -> users.findById(found.getUserId()));
    }

    @Transactional
    public void deleteExpired() {
        links.deleteExpired(LocalDateTime.now());
    }
}
