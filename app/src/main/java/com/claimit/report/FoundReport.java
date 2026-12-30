package com.claimit.report;

import com.claimit.lifecycle.WaitingRules;
import com.claimit.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "found_reports")
public class FoundReport extends ItemReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "found_id")
    private Long id;

    @Column(name = "date_found")
    private LocalDate dateFound;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "return_way")
    private ReturnWay returnWay;

    /** Where it was left and any note. Never shown on the public page. */
    @Column(name = "place_note")
    private String placeNote;

    @Column(name = "question_1")
    private String question1;

    @Column(name = "question_2")
    private String question2;

    protected FoundReport() {
        // needed by JPA
    }

    public FoundReport(AppUser reporter, FoundForm form, String photo) {
        super(reporter, form, photo, WaitingRules.FOUND_OPEN_DAYS);
        this.dateFound = form.getItemDate();
        this.returnWay = form.getReturnWay();
        this.placeNote = form.getReturnWay() == ReturnWay.SAFE_PLACE ? blankToNull(form.getPlaceNote()) : null;
        this.question1 = form.getQuestion1().trim();
        this.question2 = blankToNull(form.getQuestion2());
    }

    public Long getId() {
        return id;
    }

    public LocalDate getDateFound() {
        return dateFound;
    }

    public ReturnWay getReturnWay() {
        return returnWay;
    }

    public String getPlaceNote() {
        return placeNote;
    }

    /** For example, when the finder later hands the item to the police station. */
    public void moveTo(String newPlace) {
        this.returnWay = ReturnWay.SAFE_PLACE;
        this.placeNote = newPlace.trim();
    }

    public String getQuestion1() {
        return question1;
    }

    public String getQuestion2() {
        return question2;
    }

    @Override
    public void removePrivateDetails() {
        super.removePrivateDetails();
        this.placeNote = null;
        this.question1 = REMOVED;
        this.question2 = null;
    }
}
