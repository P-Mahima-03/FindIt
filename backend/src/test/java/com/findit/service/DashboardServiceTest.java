package com.findit.service;

import com.findit.dto.DashboardDtos.*;
import com.findit.model.*;
import com.findit.repo.*;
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

    @InjectMocks DashboardService service;

    @Test
    void categoryBreakdownMapsRepositoryRows() {
        when(items.countGroupedByCategory()).thenReturn(List.<Object[]>of(
                new Object[]{"Electronics", 4L},
                new Object[]{"Books", 2L}
        ));

        List<CategoryCountDto> result = service.buildCategoryBreakdown();

        assertEquals(2, result.size());
        assertEquals(new CategoryCountDto("Electronics", 4), result.get(0));
        assertEquals(new CategoryCountDto("Books", 2), result.get(1));
    }

    @Test
    void categoryBreakdownReturnsEmptyListWhenNoCategories() {
        when(items.countGroupedByCategory()).thenReturn(List.of());

        assertTrue(service.buildCategoryBreakdown().isEmpty());
    }

    @Test
    void sevenDayTrendIncludesSevenDaysAndCountsLostAndFoundItems() {
        LocalDate today = LocalDate.now();

        Item lost = new Item();
        lost.setType(ItemType.LOST);
        lost.setEventDate(today);

        Item found = new Item();
        found.setType(ItemType.FOUND);
        found.setEventDate(today);

        Item older = new Item();
        older.setType(ItemType.LOST);
        older.setEventDate(today.minusDays(7));

        Item withoutDate = new Item();
        withoutDate.setType(ItemType.LOST);

        when(items.findAll()).thenReturn(List.of(lost, found, older, withoutDate));

        List<TrendPointDto> result = service.buildSevenDayTrend();

        assertEquals(7, result.size());
        TrendPointDto lastDay = result.get(6);
        assertEquals(today.format(java.time.format.DateTimeFormatter.ofPattern("MMM d")),
                lastDay.label());
        assertEquals(1, lastDay.lost());
        assertEquals(1, lastDay.found());
        assertEquals(0, result.get(0).lost());
    }

    @Test
    void sevenDayTrendReturnsZeroCountsWhenNoItemsExist() {
        when(items.findAll()).thenReturn(List.of());

        List<TrendPointDto> result = service.buildSevenDayTrend();

        assertEquals(7, result.size());
        assertTrue(result.stream().allMatch(
                point -> point.lost() == 0 && point.found() == 0));
    }
}
