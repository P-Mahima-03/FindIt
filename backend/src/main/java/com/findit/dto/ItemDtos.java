package com.findit.dto;

import com.findit.model.Item;
import com.findit.model.ItemStatus;
import com.findit.model.ItemType;
import com.findit.model.ModerationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class ItemDtos {
    private ItemDtos() {}

    public record ItemRequest(
            @NotBlank(message = "Item title is required")
            @Size(min = 3, max = 160, message = "Title must be between 3 and 160 characters")
            String title,

            @NotBlank(message = "Description is required")
            @Size(min = 10, max = 1500, message = "Description must be at least 10 characters")
            String description,

            @NotNull(message = "Report type (LOST or FOUND) is required")
            ItemType type,

            @NotBlank(message = "Category is required")
            @Size(max = 80, message = "Category is too long")
            String category,

            @NotBlank(message = "Location is required")
            @Size(min = 2, max = 200, message = "Location must be between 2 and 200 characters")
            String location,

            @NotNull(message = "Event date is required")
            @PastOrPresent(message = "Date cannot be in the future")
            LocalDate eventDate,

            ItemStatus status
    ) {}

    public record FlagItemRequest(
            @NotBlank(message = "Please provide a reason for reporting this listing")
            @Size(min = 5, max = 500, message = "Reason must be between 5 and 500 characters")
            String reason
    ) {}

    public record ItemDto(
            Long id,
            String title,
            String description,
            ItemType type,
            String category,
            String location,
            LocalDate eventDate,
            String reporterName,
            String reporterEmail,
            Long reporterId,
            String imageUrl,
            ItemStatus status,
            boolean flagged,
            String flagReason,
            String flaggedByName,
            LocalDateTime flaggedAt,
            boolean staffVerified,
            String verifiedByName,
            LocalDateTime verifiedAt,
            String staffNotes,
            String assignedStaffName,
            String handoverToName,
            String handoverToEmail,
            String handoverStudentId,
            String handoverNote,
            String handoverByName,
            LocalDateTime handoverAt,
            ModerationStatus moderationStatus,
            String moderationNote,
            String moderatedByName,
            LocalDateTime moderatedAt,
            long pendingClaimCount,
            long claimCount,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        public static ItemDto from(Item item, long pendingClaimCount, long claimCount) {
            return new ItemDto(
                    item.getId(),
                    item.getTitle(),
                    item.getDescription(),
                    item.getType(),
                    item.getCategory(),
                    item.getLocation(),
                    item.getEventDate(),
                    item.getReporterName(),
                    item.getReporterEmail(),
                    item.getReporter() != null ? item.getReporter().getId() : null,
                    item.getImageUrl(),
                    item.getStatus(),
                    item.isFlagged(),
                    item.getFlagReason(),
                    item.getFlaggedBy() != null ? item.getFlaggedBy().getFullName() : null,
                    item.getFlaggedAt(),
                    item.isStaffVerified(),
                    item.getVerifiedBy() != null ? item.getVerifiedBy().getFullName() : null,
                    item.getVerifiedAt(),
                    item.getStaffNotes(),
                    item.getAssignedStaff() != null ? item.getAssignedStaff().getFullName() : null,
                    item.getHandoverToName(),
                    item.getHandoverToEmail(),
                    item.getHandoverStudentId(),
                    item.getHandoverNote(),
                    item.getHandoverBy() != null ? item.getHandoverBy().getFullName() : null,
                    item.getHandoverAt(),
                    item.getModerationStatus(),
                    item.getModerationNote(),
                    item.getModeratedBy() != null ? item.getModeratedBy().getFullName() : null,
                    item.getModeratedAt(),
                    pendingClaimCount,
                    claimCount,
                    item.getCreatedAt(),
                    item.getUpdatedAt()
            );
        }
    }

    public record PageResponse<T>(
            List<T> content,
            int page,
            int size,
            long totalElements,
            int totalPages,
            boolean first,
            boolean last
    ) {}
}
