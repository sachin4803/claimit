package com.claimit.account;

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

/** A link that was sent by email. It works once and for a limited time. */
@Entity
@Table(name = "email_links")
public class EmailLink {

    public enum Purpose { CONFIRM_EMAIL, NEW_PASSWORD }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "link_id")
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "purpose")
    private Purpose purpose;

    @Column(name = "fingerprint")
    private String fingerprint;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    protected EmailLink() {
        // needed by JPA
    }

    EmailLink(Long userId, Purpose purpose, String fingerprint, LocalDateTime expiresAt) {
        this.userId = userId;
        this.purpose = purpose;
        this.fingerprint = fingerprint;
        this.expiresAt = expiresAt;
    }

    public Long getUserId() {
        return userId;
    }

    boolean isExpired() {
        return LocalDateTime.now().isAfter(expiresAt);
    }
}
