package com.claimit.report;

import com.claimit.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** What a lost report and a found report have in common. */
@MappedSuperclass
public abstract class ItemReport {

    public static final String REMOVED = "(removed)";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private AppUser reporter;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "category")
    private Category category;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "colour")
    private Colour colour;

    @Column(name = "brand")
    private String brand;

    @Column(name = "name_on_item")
    private String nameOnItem;

    @Column(name = "description")
    private String description;

    @Column(name = "photo")
    private String photo;

    @Column(name = "area_name")
    private String areaName;

    @Column(name = "latitude")
    private double latitude;

    @Column(name = "longitude")
    private double longitude;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status")
    private ReportStatus status = ReportStatus.OPEN;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    /** The meaning of the description as numbers, worked out once and kept for matching. */
    @Column(name = "embedding")
    private byte[] embedding;

    @Column(name = "open_until")
    private LocalDate openUntil;

    @Column(name = "asked_on")
    private LocalDate askedOn;

    @Column(name = "closed_on")
    private LocalDate closedOn;

    /** Stops two people from changing the same report at the same moment. */
    @Version
    @Column(name = "version")
    private int version;

    protected ItemReport() {
        // needed by JPA
    }

    protected ItemReport(AppUser reporter, ItemForm form, String photo, int openDays) {
        this.openUntil = LocalDate.now().plusDays(openDays);
        this.reporter = reporter;
        this.category = form.getCategory();
        this.colour = form.getColour();
        this.brand = blankToNull(form.getBrand());
        this.nameOnItem = blankToNull(form.getNameOnItem());
        this.description = form.getDescription().trim();
        this.photo = photo;
        this.areaName = form.getAreaName().trim();
        this.latitude = form.getLatitude();
        this.longitude = form.getLongitude();
    }

    protected static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }

    public boolean isOpen() {
        return status == ReportStatus.OPEN;
    }

    public void close() {
        this.status = ReportStatus.CLOSED;
        this.closedOn = LocalDate.now();
    }

    /** Also used for "yes, keep looking" while the report is still open. */
    public void keepOpen(int days) {
        this.status = ReportStatus.OPEN;
        this.openUntil = LocalDate.now().plusDays(days);
        this.askedOn = null;
        this.closedOn = null;
    }

    public void markAsked() {
        this.askedOn = LocalDate.now();
    }

    public void markClaimed() {
        this.status = ReportStatus.CLAIMED;
    }

    /** The claim was not right, so the report waits again. It gets at least a week, even if its time was over. */
    public void keepOpenAfterWrongClaim() {
        this.status = ReportStatus.OPEN;
        LocalDate week = LocalDate.now().plusDays(7);
        if (openUntil.isBefore(week)) {
            this.openUntil = week;
        }
    }

    public void markReturned() {
        this.status = ReportStatus.RETURNED;
        this.closedOn = LocalDate.now();
    }

    public void closeIfNotFinished() {
        if (status == ReportStatus.OPEN || status == ReportStatus.CLAIMED) {
            close();
        }
    }

    /** Only the category, colour, area, date and status are kept. */
    public void removePrivateDetails() {
        this.description = REMOVED;
        this.brand = null;
        this.nameOnItem = null;
        this.photo = null;
        this.embedding = null;
    }

    public boolean isDetailsRemoved() {
        return REMOVED.equals(description);
    }

    public byte[] getEmbedding() {
        return embedding;
    }

    public void setEmbedding(byte[] embedding) {
        this.embedding = embedding;
    }

    public LocalDate getOpenUntil() {
        return openUntil;
    }

    public LocalDate getAskedOn() {
        return askedOn;
    }

    public LocalDate getClosedOn() {
        return closedOn;
    }

    public AppUser getReporter() {
        return reporter;
    }

    public Category getCategory() {
        return category;
    }

    public Colour getColour() {
        return colour;
    }

    public String getBrand() {
        return brand;
    }

    public String getNameOnItem() {
        return nameOnItem;
    }

    public String getDescription() {
        return description;
    }

    public String getPhoto() {
        return photo;
    }

    public String getAreaName() {
        return areaName;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public ReportStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
