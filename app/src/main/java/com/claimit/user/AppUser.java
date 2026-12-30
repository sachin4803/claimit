package com.claimit.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "users")
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Long id;

    @Column(name = "name")
    private String name;

    @Column(name = "email")
    private String email;

    @Column(name = "phone")
    private String phone;

    @Column(name = "password_hash")
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "account_status")
    private AccountStatus accountStatus = AccountStatus.ACTIVE;

    @Column(name = "email_verified")
    private boolean emailVerified;

    /** Goes up when the password changes, which ends all older sessions. */
    @Column(name = "login_version")
    private int loginVersion;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    protected AppUser() {
        // needed by JPA
    }

    public AppUser(String name, String email, String phone, String passwordHash) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.passwordHash = passwordHash;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void confirmEmail() {
        this.emailVerified = true;
    }

    public void changePassword(String newPasswordHash) {
        this.passwordHash = newPasswordHash;
        this.loginVersion++;
    }

    public void changePhone(String newPhone) {
        this.phone = newPhone == null || newPhone.isBlank() ? null : newPhone;
    }

    public void delete() {
        this.name = "Deleted user";
        this.email = "deleted-" + id + "@claimit.invalid";
        this.phone = null;
        this.passwordHash = "{bcrypt}deleted"; // no password can match this
        this.accountStatus = AccountStatus.DELETED;
        this.loginVersion++;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public int getLoginVersion() {
        return loginVersion;
    }

    public boolean isPaused() {
        return accountStatus == AccountStatus.PAUSED;
    }

    public void pause() {
        this.accountStatus = AccountStatus.PAUSED;
    }

    /** What the other person sees once both have agreed. */
    public String getContact() {
        return phone != null ? phone : email;
    }

    public AccountStatus getAccountStatus() {
        return accountStatus;
    }
}
