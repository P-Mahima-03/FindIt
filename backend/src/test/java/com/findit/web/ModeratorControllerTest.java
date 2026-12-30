package com.findit.web;

import com.findit.dto.ClaimDtos.ClaimDto;
import com.findit.dto.DashboardDtos.ActivityLogDto;
import com.findit.dto.ItemDtos.ItemDto;
import com.findit.dto.RoleDtos.*;
import com.findit.model.*;
import com.findit.security.CurrentUser;
import com.findit.service.ModeratorService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ModeratorControllerTest {

    @Mock ModeratorService moderatorService;
    @Mock CurrentUser currentUser;
    @Mock User moderator;

    @InjectMocks ModeratorController controller;

    @Test
    void statsReturnsModeratorStatistics() {
        ModeratorStatsDto stats = new ModeratorStatsDto(1, 2, 3, 4, 5, 6, 7);
        when(moderatorService.getStats()).thenReturn(stats);

        assertSame(stats, controller.stats());
    }

    @Test
    void itemsUsesRequestedFilter() {
        List<ItemDto> items = List.of();
        when(moderatorService.listItems("restricted")).thenReturn(items);

        assertSame(items, controller.items("restricted"));
    }

    @Test
    void reviewItemUsesCurrentModerator() {
        ModerationReviewRequest request = new ModerationReviewRequest("APPROVE", "Valid report");
        when(currentUser.require()).thenReturn(moderator);

        controller.reviewItem(10L, request);

        verify(moderatorService).reviewItem(10L, request, moderator);
    }

    @Test
    void duplicatesReturnsDetectedGroups() {
        List<DuplicateGroupDto> groups = List.of();
        when(moderatorService.detectDuplicates()).thenReturn(groups);

        assertSame(groups, controller.duplicates());
    }

    @Test
    void disputedClaimsReturnsClaims() {
        List<ClaimDto> claims = List.of();
        when(moderatorService.listDisputedClaims()).thenReturn(claims);

        assertSame(claims, controller.disputedClaims());
    }

    @Test
    void resolveDisputeUsesCurrentModerator() {
        ModerationClaimResolveRequest request =
                new ModerationClaimResolveRequest(ClaimStatus.APPROVED, "Evidence verified");
        when(currentUser.require()).thenReturn(moderator);

        controller.resolveDispute(5L, request);

        verify(moderatorService).resolveDisputedClaim(5L, request, moderator);
    }

    @Test
    void userRiskSummariesReturnsUsers() {
        List<UserModerationSummaryDto> users = List.of();
        when(moderatorService.listUserRiskSummaries()).thenReturn(users);

        assertSame(users, controller.userRiskSummaries());
    }

    @Test
    void activityReturnsModerationHistory() {
        List<ActivityLogDto> activity = List.of();
        when(moderatorService.getModerationHistory()).thenReturn(activity);

        assertSame(activity, controller.activity());
    }
}
