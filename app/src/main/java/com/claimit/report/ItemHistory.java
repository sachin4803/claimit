package com.claimit.report;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/** One dated line in the story of a found item. Lines are only ever added. */
@Entity
@Table(name = "item_history")
public class ItemHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "history_id")
    private Long id;

    @Column(name = "found_id")
    private Long foundId;

    @Column(name = "event")
    private String event;

    @Column(name = "event_time")
    private LocalDateTime eventTime = LocalDateTime.now();

    protected ItemHistory() {
        // needed by JPA
    }

    public ItemHistory(Long foundId, String event) {
        this.foundId = foundId;
        this.event = event;
    }

    public Long getId() {
        return id;
    }

    public String getEvent() {
        return event;
    }

    public LocalDateTime getEventTime() {
        return eventTime;
    }
}
