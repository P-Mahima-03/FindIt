package com.findit.dto;

import com.findit.model.Claim;
import com.findit.model.ClaimStatus;
import com.findit.model.ItemStatus;
import com.findit.model.ItemType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public final class ClaimDtos {
    private ClaimDtos() {}

    public record ClaimRequest(
            @NotBlank(message = "Proof of ownership is required")
            @Size(min = 10, max = 1200, message = "Please provide at least 10 characters describing proof of ownership")
            String proof
    ) {}

    public record ClaimReviewRequest(
            @NotNull(message = "Claim status is required")
            ClaimStatus status,

            @Size(max = 500, message = "Review note is too long")
            String reviewNote
    ) {}

    public record DisputeClaimRequest(
            @NotBlank(message = "Please explain the dispute reason")
            @Size(min = 5, max = 500, message = "Dispute reason must be between 5 and 500 characters")
            String reason
    ) {}

    public record ClaimDto(
            Long id,
            Long itemId,
            String itemTitle,
            ItemType itemType,
            ItemStatus itemStatus,
            String itemLocation,
            String itemImageUrl,
            String itemReporterName,
            String itemReporterEmail,
            Long claimantId,
            String claimantName,
            String claimantEmail,
            String proof,
            ClaimStatus status,
            String reviewNote,
            String reviewedByName,
            LocalDateTime reviewedAt,
            boolean disputed,
            String disputeReason,
            LocalDateTime disputedAt,
            boolean handoverVerified,
            String handoverStudentId,
            String handoverNote,
            String handoverByName,
            LocalDateTime handoverAt,
            String moderationNote,
            String moderatedByName,
            LocalDateTime moderatedAt,
            LocalDateTime createdAt
    ) {
        public static ClaimDto from(Claim c) {
            return new ClaimDto(
                    c.getId(),
                    c.getItem().getId(),
                    c.getItem().getTitle(),
                    c.getItem().getType(),
                    c.getItem().getStatus(),
                    c.getItem().getLocation(),
                    c.getItem().getImageUrl(),
                    c.getItem().getReporterName(),
                    c.getItem().getReporterEmail(),
                    c.getClaimant() != null ? c.getClaimant().getId() : null,
                    c.getClaimantName(),
                    c.getClaimantEmail(),
                    c.getProof(),
                    c.getStatus(),
                    c.getReviewNote(),
                    c.getReviewedBy() != null ? c.getReviewedBy().getFullName() : null,
                    c.getReviewedAt(),
                    c.isDisputed(),
                    c.getDisputeReason(),
                    c.getDisputedAt(),
                    c.isHandoverVerified(),
                    c.getHandoverStudentId(),
                    c.getHandoverNote(),
                    c.getHandoverBy() != null ? c.getHandoverBy().getFullName() : null,
                    c.getHandoverAt(),
                    c.getModerationNote(),
                    c.getModeratedBy() != null ? c.getModeratedBy().getFullName() : null,
                    c.getModeratedAt(),
                    c.getCreatedAt()
            );
        }
    }
}
