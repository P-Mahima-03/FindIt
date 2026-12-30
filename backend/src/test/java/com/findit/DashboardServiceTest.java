package com.findit;

import com.findit.dto.DashboardDtos.*;
import com.findit.model.*;
import com.findit.repo.*;
import com.findit.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock ItemRepository items;
    @Mock ClaimRepository claims;
    @Mock ActivityLogRepository activityLogs;
    @Mock ItemService itemService;
    @Mock NotificationService notifications;

    @InjectMocks DashboardService dashboardService;

    @Test
    void categoryBreakdownMapsRepositoryResults() {
        when(items.countGroupedByCategory()).thenReturn(
                List.<Object[]>of(
                        new Object[]{"Electronics", 3L},
                        new Object[]{"Bags", 2L}
                )
        );

        List<CategoryCountDto> result = dashboardService.buildCategoryBreakdown();

        assertEquals(2, result.size());
        assertEquals("Electronics", result.get(0).category());
        assertEquals(3L, result.get(0).count());
        assertEquals("Bags", result.get(1).category());
        assertEquals(2L, result.get(1).count());
    }

    @Test
    void sevenDayTrendIncludesSevenDays() {
        when(items.findAll()).thenReturn(List.of());

        List<TrendPointDto> result = dashboardService.buildSevenDayTrend();

        assertEquals(7, result.size());
        assertTrue(result.stream().allMatch(p -> p.lost() == 0 && p.found() == 0));
    }

    @Test
    void sevenDayTrendCountsLostAndFoundItems() {
        LocalDate today = LocalDate.now();

        Item lost = mock(Item.class);
        when(lost.getEventDate()).thenReturn(today);
        when(lost.getType()).thenReturn(ItemType.LOST);

        Item found = mock(Item.class);
        when(found.getEventDate()).thenReturn(today);
        when(found.getType()).thenReturn(ItemType.FOUND);

        when(items.findAll()).thenReturn(List.of(lost, found));

        List<TrendPointDto> result = dashboardService.buildSevenDayTrend();

        TrendPointDto todayPoint = result.get(6);
        assertEquals(1L, todayPoint.lost());
        assertEquals(1L, todayPoint.found());
    }

    @Test
    void sevenDayTrendIgnoresItemsOutsideDateRange() {
        Item oldItem = mock(Item.class);
        when(oldItem.getEventDate()).thenReturn(LocalDate.now().minusDays(8));

        when(items.findAll()).thenReturn(List.of(oldItem));

        List<TrendPointDto> result = dashboardService.buildSevenDayTrend();

        assertEquals(7, result.size());
        assertTrue(result.stream().allMatch(p -> p.lost() == 0 && p.found() == 0));
    }
}
