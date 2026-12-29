package com.findit.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "items")
public class Item {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, length = 1500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ItemType type;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(nullable = false, length = 200)
    private String location;

    @Column(nullable = false)
    private LocalDate eventDate;

    @Column(nullable = false, length = 120)
    private String reporterName;

    @Column(nullable = false, length = 180)
    private String reporterEmail;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reporter_id")
    private User reporter;

    @Column(length = 300)
    private String imageUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private ItemStatus status = ItemStatus.OPEN;

    @Column(nullable = false, columnDefinition = "BOOLEAN DEFAULT FALSE NOT NULL")
    private boolean flagged = false;

    @Column(length = 500)
    private String flagReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "flagged_by_id")
    private User flaggedBy;

    private LocalDateTime flaggedAt;

    // Staff verification & assignment
    @Column(nullable = false, columnDefinition = "BOOLEAN DEFAULT FALSE NOT NULL")
    private boolean staffVerified = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "verified_by_id")
    private User verifiedBy;

    private LocalDateTime verifiedAt;

    @Column(length = 500)
    private String staffNotes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_staff_id")
    private User assignedStaff;

    // Handover tracking
    @Column(length = 120)
    private String handoverToName;

    @Column(length = 180)
    private String handoverToEmail;

    @Column(length = 80)
    private String handoverStudentId;

    @Column(length = 500)
    private String handoverNote;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "handover_by_id")
    private User handoverBy;

    private LocalDateTime handoverAt;

    // Moderation tracking
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24, columnDefinition = "VARCHAR(24) DEFAULT 'NONE' NOT NULL")
    private ModerationStatus moderationStatus = ModerationStatus.NONE;

    @Column(length = 500)
    private String moderationNote;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "moderated_by_id")
    private User moderatedBy;

    private LocalDateTime moderatedAt;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String v) { title = v; }
    public String getDescription() { return description; }
    public void setDescription(String v) { description = v; }
    public ItemType getType() { return type; }
    public void setType(ItemType v) { type = v; }
    public String getCategory() { return category; }
    public void setCategory(String v) { category = v; }
    public String getLocation() { return location; }
    public void setLocation(String v) { location = v; }
    public LocalDate getEventDate() { return eventDate; }
    public void setEventDate(LocalDate v) { eventDate = v; }
    public String getReporterName() { return reporterName; }
    public void setReporterName(String v) { reporterName = v; }
    public String getReporterEmail() { return reporterEmail; }
    public void setReporterEmail(String v) { reporterEmail = v; }
    public User getReporter() { return reporter; }
    public void setReporter(User reporter) { this.reporter = reporter; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public ItemStatus getStatus() { return status; }
    public void setStatus(ItemStatus v) { status = v; }
    public boolean isFlagged() { return flagged; }
    public void setFlagged(boolean flagged) { this.flagged = flagged; }
    public String getFlagReason() { return flagReason; }
    public void setFlagReason(String flagReason) { this.flagReason = flagReason; }
    public User getFlaggedBy() { return flaggedBy; }
    public void setFlaggedBy(User flaggedBy) { this.flaggedBy = flaggedBy; }
    public LocalDateTime getFlaggedAt() { return flaggedAt; }
    public void setFlaggedAt(LocalDateTime flaggedAt) { this.flaggedAt = flaggedAt; }
    public boolean isStaffVerified() { return staffVerified; }
    public void setStaffVerified(boolean staffVerified) { this.staffVerified = staffVerified; }
    public User getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(User verifiedBy) { this.verifiedBy = verifiedBy; }
    public LocalDateTime getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(LocalDateTime verifiedAt) { this.verifiedAt = verifiedAt; }
    public String getStaffNotes() { return staffNotes; }
    public void setStaffNotes(String staffNotes) { this.staffNotes = staffNotes; }
    public User getAssignedStaff() { return assignedStaff; }
    public void setAssignedStaff(User assignedStaff) { this.assignedStaff = assignedStaff; }
    public String getHandoverToName() { return handoverToName; }
    public void setHandoverToName(String handoverToName) { this.handoverToName = handoverToName; }
    public String getHandoverToEmail() { return handoverToEmail; }
    public void setHandoverToEmail(String handoverToEmail) { this.handoverToEmail = handoverToEmail; }
    public String getHandoverStudentId() { return handoverStudentId; }
    public void setHandoverStudentId(String handoverStudentId) { this.handoverStudentId = handoverStudentId; }
    public String getHandoverNote() { return handoverNote; }
    public void setHandoverNote(String handoverNote) { this.handoverNote = handoverNote; }
    public User getHandoverBy() { return handoverBy; }
    public void setHandoverBy(User handoverBy) { this.handoverBy = handoverBy; }
    public LocalDateTime getHandoverAt() { return handoverAt; }
    public void setHandoverAt(LocalDateTime handoverAt) { this.handoverAt = handoverAt; }
    public ModerationStatus getModerationStatus() { return moderationStatus; }
    public void setModerationStatus(ModerationStatus moderationStatus) { this.moderationStatus = moderationStatus; }
    public String getModerationNote() { return moderationNote; }
    public void setModerationNote(String moderationNote) { this.moderationNote = moderationNote; }
    public User getModeratedBy() { return moderatedBy; }
    public void setModeratedBy(User moderatedBy) { this.moderatedBy = moderatedBy; }
    public LocalDateTime getModeratedAt() { return moderatedAt; }
    public void setModeratedAt(LocalDateTime moderatedAt) { this.moderatedAt = moderatedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
