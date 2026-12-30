package com.claimit.report;

import com.claimit.lifecycle.WaitingRules;
import com.claimit.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "lost_reports")
public class LostReport extends ItemReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "lost_id")
    private Long id;

    @Column(name = "date_lost")
    private LocalDate dateLost;

    @Column(name = "search_distance_km")
    private int searchDistanceKm;

    protected LostReport() {
        // needed by JPA
    }

    public LostReport(AppUser reporter, LostForm form, String photo) {
        super(reporter, form, photo, WaitingRules.LOST_OPEN_DAYS);
        this.dateLost = form.getItemDate();
        this.searchDistanceKm = form.getSearchDistanceKm();
    }

    public Long getId() {
        return id;
    }

    public LocalDate getDateLost() {
        return dateLost;
    }

    public int getSearchDistanceKm() {
        return searchDistanceKm;
    }
}
