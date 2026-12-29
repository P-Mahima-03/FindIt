package com.findit.dto;

import com.findit.model.ActivityLog;
import java.time.LocalDateTime;
import java.util.List;

public final class DashboardDtos {
    private DashboardDtos() {}

    public record CategoryCountDto(String category, long count) {}

    public record TrendPointDto(String label, long lost, long found) {}

    public record ActivityLogDto(
            Long id,
            String actorEmail,
            String actorName,
            String action,
            String entityType,
            Long entityId,
            String details,
            LocalDateTime createdAt
    ) {
        public static ActivityLogDto from(ActivityLog log) {
            return new ActivityLogDto(
                    log.getId(),
                    log.getActorEmail(),
                    log.getActorName(),
                    log.getAction(),
                    log.getEntityType(),
                    log.getEntityId(),
                    log.getDetails(),
                    log.getCreatedAt()
            );
        }
    }

    public record DashboardStatsDto(
            long totalReports,
            long lostItems,
            long foundItems,
            long recoveredItems,
            long pendingClaims,
            long myReportsCount,
            long myPendingIncomingClaims,
            long mySubmittedClaims,
            long unreadNotifications,
            List<CategoryCountDto> categoryBreakdown,
            List<TrendPointDto> timeline,
            List<ActivityLogDto> recentActivity,
            List<ItemDtos.ItemDto> myRecentReports
    ) {}

    public record AdminStatsDto(
            long totalUsers,
            long activeUsers,
            long studentUsers,
            long staffUsers,
            long moderatorUsers,
            long adminUsers,
            long totalReports,
            long lostItems,
            long foundItems,
            long recoveredItems,
            long handedOverItems,
            long restrictedItems,
            long flaggedReports,
            long totalClaims,
            long pendingClaims,
            long approvedClaims,
            long rejectedClaims,
            long disputedClaims,
            double recoveryRate,
            List<CategoryCountDto> categoryBreakdown,
            List<TrendPointDto> timeline
    ) {}
}
