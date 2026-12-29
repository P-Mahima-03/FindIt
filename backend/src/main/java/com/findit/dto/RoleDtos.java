package com.findit.dto;

import com.findit.model.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public final class RoleDtos {
    private RoleDtos() {}

    // Notifications
    public record NotificationDto(
            Long id,
            String title,
            String message,
            String type,
            boolean read,
            String entityType,
            Long entityId,
            LocalDateTime createdAt
    ) {
        public static NotificationDto from(Notification n) {
            return new NotificationDto(
                    n.getId(), n.getTitle(), n.getMessage(), n.getType(),
                    n.isRead(), n.getEntityType(), n.getEntityId(), n.getCreatedAt()
            );
        }
    }

    // Categories
    public record CategoryRequest(
            @NotBlank(message = "Category name is required")
            @Size(min = 2, max = 80, message = "Category name must be between 2 and 80 characters")
            String name,
            @Size(max = 300, message = "Description is too long")
            String description
    ) {}

    public record CategoryStatusRequest(boolean active) {}

    public record CategoryDto(
            Long id,
            String name,
            String description,
            boolean active,
            long itemCount,
            LocalDateTime createdAt
    ) {}

    // Staff DTOs
    public record StaffVerifyRequest(
            @Size(max = 500, message = "Notes are too long")
            String staffNotes
    ) {}

    public record StaffStatusRequest(
            @NotNull(message = "Status is required")
            ItemStatus status,
            @Size(max = 500, message = "Notes are too long")
            String staffNotes
    ) {}

    public record StaffHandoverRequest(
            @NotBlank(message = "Recipient name is required")
            @Size(max = 120)
            String recipientName,
            @Size(max = 180)
            String recipientEmail,
            @NotBlank(message = "Student ID verification number is required")
            @Size(max = 80)
            String studentIdNumber,
            @Size(max = 500)
            String handoverNote
    ) {}

    public record StaffStatsDto(
            long pendingVerification,
            long newlyReportedFound,
            long verifiedItems,
            long pendingHandovers,
            long completedHandovers,
            long pendingClaims,
            long approvedClaimsAwaitingHandover,
            long totalHandledByStaff
    ) {}

    // Moderator DTOs
    public record ModerationReviewRequest(
            @NotBlank(message = "Decision is required (APPROVE, REJECT, or RESTRICT)")
            String decision,
            @NotBlank(message = "Moderation reason/feedback is required")
            @Size(min = 5, max = 500, message = "Reason must be between 5 and 500 characters")
            String reason
    ) {}

    public record ModerationClaimResolveRequest(
            @NotNull(message = "Decision status is required")
            ClaimStatus status,
            @NotBlank(message = "Moderation feedback is required")
            @Size(min = 5, max = 500)
            String moderationNote
    ) {}

    public record ModeratorStatsDto(
            long flaggedItems,
            long restrictedItems,
            long approvedModerations,
            long rejectedModerations,
            long disputedClaims,
            long potentialDuplicates,
            long usersWithFlags
    ) {}

    public record DuplicateGroupDto(
            String key,
            String reason,
            List<ItemDtos.ItemDto> items
    ) {}

    public record UserModerationSummaryDto(
            Long id,
            String fullName,
            String email,
            Role role,
            String department,
            boolean enabled,
            long totalReports,
            long flaggedReports,
            long restrictedReports,
            long rejectedClaims,
            String riskLevel
    ) {}
}
