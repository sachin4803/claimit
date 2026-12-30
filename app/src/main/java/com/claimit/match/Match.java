package com.claimit.match;

import com.claimit.report.FoundReport;
import com.claimit.report.LostReport;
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
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "matches")
public class Match {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "match_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lost_id")
    private LostReport lost;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "found_id")
    private FoundReport found;

    @Column(name = "similarity")
    private double similarity;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "result")
    private MatchResult result;

    /** May contain hidden details. Shown only to the finder. */
    @Column(name = "ai_reason")
    private String reason;

    @Column(name = "checked_by_ai")
    private boolean checkedByAi;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    protected Match() {
        // needed by JPA
    }

    public Match(LostReport lost, FoundReport found, Suggestion suggestion) {
        this.lost = lost;
        this.found = found;
        this.similarity = suggestion.similarity();
        this.result = suggestion.verdict().result();
        this.reason = suggestion.verdict().reason();
        this.checkedByAi = suggestion.checkedByAi();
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

    public MatchResult getResult() {
        return result;
    }

    public String getReason() {
        return reason;
    }

    public boolean isCheckedByAi() {
        return checkedByAi;
    }

    public void removeReason() {
        this.reason = null;
    }
}
