package com.claimit.claim;

import com.claimit.report.FoundReport;
import com.claimit.report.LostReport;
import com.claimit.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** "This is mine." Every step a claim can take is a method here, and each one checks if it is allowed. */
@Entity
@Table(name = "claims")
public class Claim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "claim_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lost_id")
    private LostReport lost;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "found_id")
    private FoundReport found;

    @Column(name = "answer_1")
    private String answer1;

    @Column(name = "answer_2")
    private String answer2;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status")
    private ClaimStatus status = ClaimStatus.WAITING;

    @Column(name = "owner_confirmed")
    private boolean ownerConfirmed;

    @Column(name = "owner_returned")
    private boolean ownerReturned;

    @Column(name = "finder_returned")
    private boolean finderReturned;

    /** The person who reported a problem. While this is set, the claim is on hold. */
    @Column(name = "held_by")
    private Long heldBy;

    @Column(name = "accepted_on")
    private LocalDate acceptedOn;

    @Column(name = "reminded_on")
    private LocalDate remindedOn;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    @Version
    @Column(name = "version")
    private int version;

    protected Claim() {
        // needed by JPA
    }

    public Claim(LostReport lost, FoundReport found, String answer1, String answer2) {
        this.lost = lost;
        this.found = found;
        this.answer1 = answer1.trim();
        this.answer2 = answer2 == null || answer2.isBlank() ? null : answer2.trim();
    }

    /** The finder agrees that this person is the owner. */
    public void accept() {
        require(status == ClaimStatus.WAITING && !isOnHold() && found.isOpen() && lost.isOpen());
        status = ClaimStatus.ACCEPTED;
        acceptedOn = LocalDate.now();
        remindedOn = null;
        found.markClaimed();
        lost.markClaimed();
    }

    public void decline() {
        require(status == ClaimStatus.WAITING);
        status = ClaimStatus.DECLINED;
    }

    /** The owner has seen the photo and says yes. Contact details or the place are shown after this. */
    public void confirm() {
        require(status == ClaimStatus.ACCEPTED && !isOnHold() && !ownerConfirmed);
        ownerConfirmed = true;
    }

    /** The owner has seen the photo or the item and says no. Both reports open again. */
    public void notMine() {
        require(status == ClaimStatus.ACCEPTED && !ownerReturned && !finderReturned);
        status = ClaimStatus.NOT_MINE;
        found.keepOpenAfterWrongClaim();
        lost.keepOpenAfterWrongClaim();
    }

    /** Both people say that the item is back. The second one closes the case. */
    public void markReturned(boolean byOwner) {
        require(status == ClaimStatus.ACCEPTED && ownerConfirmed && !isOnHold());
        if (byOwner) {
            ownerReturned = true;
        } else {
            finderReturned = true;
        }
        if (ownerReturned && finderReturned) {
            status = ClaimStatus.RETURNED;
            found.markReturned();
            lost.markReturned();
        }
    }

    public boolean isActive() {
        return status == ClaimStatus.WAITING || status == ClaimStatus.ACCEPTED;
    }

    /** Stops an unfinished claim. If it was accepted, both reports open again. */
    public void end() {
        require(isActive());
        if (status == ClaimStatus.ACCEPTED) {
            found.keepOpenAfterWrongClaim();
            lost.keepOpenAfterWrongClaim();
        }
        status = ClaimStatus.ENDED;
        heldBy = null;
    }

    /**
     * Nobody finished the claim in time. If one of them already said that the item is back, that is
     * believed. If not, the item needs a new chance to reach its owner.
     */
    public void finishAfterLongSilence() {
        if (status == ClaimStatus.ACCEPTED && !isOnHold() && (ownerReturned || finderReturned)) {
            status = ClaimStatus.RETURNED;
            found.markReturned();
            lost.markReturned();
        } else {
            end();
        }
    }

    public void markReminded() {
        remindedOn = LocalDate.now();
    }

    public void hold(Long userId) {
        require(!isOnHold() && (status == ClaimStatus.WAITING || status == ClaimStatus.ACCEPTED));
        heldBy = userId;
    }

    /** Only the person who reported the problem can let the claim go on. */
    public void resume(Long userId) {
        require(userId.equals(heldBy));
        heldBy = null;
    }

    private static void require(boolean allowed) {
        if (!allowed) {
            throw new ClaimActionException("This step is not possible now");
        }
    }

    public boolean isOnHold() {
        return heldBy != null;
    }

    public boolean isPhotoVisibleToOwner() {
        return (status == ClaimStatus.ACCEPTED || status == ClaimStatus.RETURNED) && !isOnHold();
    }

    public boolean isContactShared() {
        return status == ClaimStatus.ACCEPTED && ownerConfirmed && !isOnHold();
    }

    public void removeAnswers() {
        answer1 = LostReport.REMOVED;
        answer2 = null;
    }

    public AppUser getOwner() {
        return lost.getReporter();
    }

    public AppUser getFinder() {
        return found.getReporter();
    }

    public Long getId() {
        return id;
    }

    public LostReport getLost() {
        return lost;
    }

    public FoundReport getFound() {
        return found;
    }

    public String getAnswer1() {
        return answer1;
    }

    public String getAnswer2() {
        return answer2;
    }

    public ClaimStatus getStatus() {
        return status;
    }

    public boolean isOwnerConfirmed() {
        return ownerConfirmed;
    }

    public boolean isOwnerReturned() {
        return ownerReturned;
    }

    public boolean isFinderReturned() {
        return finderReturned;
    }

    public LocalDate getAcceptedOn() {
        return acceptedOn;
    }

    public LocalDate getRemindedOn() {
        return remindedOn;
    }

    public LocalDate getCreatedOn() {
        return createdAt.toLocalDate();
    }

    public Long getHeldBy() {
        return heldBy;
    }
}
