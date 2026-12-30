package com.claimit.claim;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "problem_reports")
public class ProblemReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "problem_id")
    private Long id;

    @Column(name = "claim_id")
    private Long claimId;

    @Column(name = "raised_by")
    private Long raisedBy;

    @Column(name = "about_user")
    private Long aboutUser;

    @Column(name = "reason")
    private String reason;

    @Column(name = "raised_at")
    private LocalDateTime raisedAt = LocalDateTime.now();

    protected ProblemReport() {
        // needed by JPA
    }

    public ProblemReport(Long claimId, Long raisedBy, Long aboutUser, String reason) {
        this.claimId = claimId;
        this.raisedBy = raisedBy;
        this.aboutUser = aboutUser;
        this.reason = reason;
    }

    public Long getId() {
        return id;
    }
}
