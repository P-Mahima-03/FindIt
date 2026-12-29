package com.findit.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "claims")
public class Claim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "claimant_id")
    private User claimant;

    @Column(nullable = false, length = 120)
    private String claimantName;

    @Column(nullable = false, length = 180)
    private String claimantEmail;

    @Column(nullable = false, length = 1200)
    private String proof;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private ClaimStatus status = ClaimStatus.PENDING;

    @Column(length = 500)
    private String reviewNote;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by_id")
    private User reviewedBy;

    private LocalDateTime reviewedAt;

    // Dispute tracking (for Moderators)
    @Column(nullable = false, columnDefinition = "BOOLEAN DEFAULT FALSE NOT NULL")
    private boolean disputed = false;

    @Column(length = 500)
    private String disputeReason;

    private LocalDateTime disputedAt;

    // Staff handover verification
    @Column(nullable = false, columnDefinition = "BOOLEAN DEFAULT FALSE NOT NULL")
    private boolean handoverVerified = false;

    @Column(length = 80)
    private String handoverStudentId;

    @Column(length = 500)
    private String handoverNote;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "handover_by_id")
    private User handoverBy;

    private LocalDateTime handoverAt;

    // Moderation resolution
    @Column(length = 500)
    private String moderationNote;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "moderated_by_id")
    private User moderatedBy;

    private LocalDateTime moderatedAt;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public Item getItem() { return item; }
    public void setItem(Item v) { item = v; }
    public User getClaimant() { return claimant; }
    public void setClaimant(User claimant) { this.claimant = claimant; }
    public String getClaimantName() { return claimantName; }
    public void setClaimantName(String v) { claimantName = v; }
    public String getClaimantEmail() { return claimantEmail; }
    public void setClaimantEmail(String v) { claimantEmail = v; }
    public String getProof() { return proof; }
    public void setProof(String v) { proof = v; }
    public ClaimStatus getStatus() { return status; }
    public void setStatus(ClaimStatus v) { status = v; }
    public String getReviewNote() { return reviewNote; }
    public void setReviewNote(String reviewNote) { this.reviewNote = reviewNote; }
    public User getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(User reviewedBy) { this.reviewedBy = reviewedBy; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(LocalDateTime reviewedAt) { this.reviewedAt = reviewedAt; }
    public boolean isDisputed() { return disputed; }
    public void setDisputed(boolean disputed) { this.disputed = disputed; }
    public String getDisputeReason() { return disputeReason; }
    public void setDisputeReason(String disputeReason) { this.disputeReason = disputeReason; }
    public LocalDateTime getDisputedAt() { return disputedAt; }
    public void setDisputedAt(LocalDateTime disputedAt) { this.disputedAt = disputedAt; }
    public boolean isHandoverVerified() { return handoverVerified; }
    public void setHandoverVerified(boolean handoverVerified) { this.handoverVerified = handoverVerified; }
    public String getHandoverStudentId() { return handoverStudentId; }
    public void setHandoverStudentId(String handoverStudentId) { this.handoverStudentId = handoverStudentId; }
    public String getHandoverNote() { return handoverNote; }
    public void setHandoverNote(String handoverNote) { this.handoverNote = handoverNote; }
    public User getHandoverBy() { return handoverBy; }
    public void setHandoverBy(User handoverBy) { this.handoverBy = handoverBy; }
    public LocalDateTime getHandoverAt() { return handoverAt; }
    public void setHandoverAt(LocalDateTime handoverAt) { this.handoverAt = handoverAt; }
    public String getModerationNote() { return moderationNote; }
    public void setModerationNote(String moderationNote) { this.moderationNote = moderationNote; }
    public User getModeratedBy() { return moderatedBy; }
    public void setModeratedBy(User moderatedBy) { this.moderatedBy = moderatedBy; }
    public LocalDateTime getModeratedAt() { return moderatedAt; }
    public void setModeratedAt(LocalDateTime moderatedAt) { this.moderatedAt = moderatedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
