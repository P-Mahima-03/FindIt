package com.findit.service;

import com.findit.dto.DashboardDtos.*;
import com.findit.dto.ItemDtos.ItemDto;
import com.findit.model.*;
import com.findit.repo.ActivityLogRepository;
import com.findit.repo.ClaimRepository;
import com.findit.repo.ItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final DateTimeFormatter LABEL_FMT = DateTimeFormatter.ofPattern("MMM d");

    private final ItemRepository items;
    private final ClaimRepository claims;
    private final ActivityLogRepository activityLogs;
    private final ItemService itemService;
    private final NotificationService notifications;

    public DashboardService(
            ItemRepository items,
            ClaimRepository claims,
            ActivityLogRepository activityLogs,
            ItemService itemService,
            NotificationService notifications
    ) {
        this.items = items;
        this.claims = claims;
        this.activityLogs = activityLogs;
        this.itemService = itemService;
        this.notifications = notifications;
    }

    public DashboardStatsDto getStats(User user) {
        long totalReports = items.count();
        long lostItems = items.countByType(ItemType.LOST);
        long foundItems = items.countByType(ItemType.FOUND);
        long recoveredItems = items.countByStatus(ItemStatus.CLAIMED) + items.countByStatus(ItemStatus.HANDED_OVER);
        long pendingClaims = claims.countByStatus(ClaimStatus.PENDING);

        long myReportsCount = items.countByReporterEmailIgnoreCase(user.getEmail());
        long myPendingIncoming = claims.countByItemReporterEmailIgnoreCaseAndStatus(user.getEmail(), ClaimStatus.PENDING);
        long mySubmitted = claims.findByClaimantEmailIgnoreCaseOrderByCreatedAtDesc(user.getEmail()).size();
        long unreadNotifications = notifications.unreadCount(user);

        List<CategoryCountDto> categories = buildCategoryBreakdown();
        List<TrendPointDto> timeline = buildSevenDayTrend();

        List<ActivityLogDto> recentActivity = activityLogs.findTop15ByOrderByCreatedAtDesc()
                .stream()
                .map(ActivityLogDto::from)
                .toList();

        List<ItemDto> myRecentReports = items.findTop5ByReporterEmailIgnoreCaseOrderByCreatedAtDesc(user.getEmail())
                .stream()
                .map(itemService::toDto)
                .toList();

        return new DashboardStatsDto(
                totalReports,
                lostItems,
                foundItems,
                recoveredItems,
                pendingClaims,
                myReportsCount,
                myPendingIncoming,
                mySubmitted,
                unreadNotifications,
                categories,
                timeline,
                recentActivity,
                myRecentReports
        );
    }

    public List<CategoryCountDto> buildCategoryBreakdown() {
        return items.countGroupedByCategory().stream()
                .map(row -> new CategoryCountDto(String.valueOf(row[0]), ((Number) row[1]).longValue()))
                .toList();
    }

    public List<TrendPointDto> buildSevenDayTrend() {
        LocalDate today = LocalDate.now();
        Map<LocalDate, long[]> dayCounts = new LinkedHashMap<>();
        for (int i = 6; i >= 0; i--) {
            dayCounts.put(today.minusDays(i), new long[]{0L, 0L});
        }
        for (Item item : items.findAll()) {
            if (item.getEventDate() != null && dayCounts.containsKey(item.getEventDate())) {
                long[] pair = dayCounts.get(item.getEventDate());
                if (item.getType() == ItemType.LOST) {
                    pair[0]++;
                } else {
                    pair[1]++;
                }
            }
        }
        return dayCounts.entrySet().stream()
                .map(e -> new TrendPointDto(e.getKey().format(LABEL_FMT), e.getValue()[0], e.getValue()[1]))
                .toList();
    }
}
