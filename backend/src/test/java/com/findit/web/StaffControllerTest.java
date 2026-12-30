package com.findit.web;

import com.findit.dto.ClaimDtos.ClaimDto;
import com.findit.dto.ClaimDtos.ClaimReviewRequest;
import com.findit.dto.DashboardDtos.ActivityLogDto;
import com.findit.dto.ItemDtos.ItemDto;
import com.findit.dto.RoleDtos.*;
import com.findit.model.*;
import com.findit.security.CurrentUser;
import com.findit.service.StaffService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StaffControllerTest {

    @Mock StaffService staffService;
    @Mock CurrentUser currentUser;
    @Mock User staff;

    @InjectMocks StaffController controller;

    @Test
    void statsReturnsStaffStatistics() {
        StaffStatsDto stats = new StaffStatsDto(1, 2, 3, 4, 5, 6, 7, 8);
        when(staffService.getStats()).thenReturn(stats);

        assertSame(stats, controller.stats());
    }

    @Test
    void itemsUsesRequestedFilter() {
        List<ItemDto> items = List.of();
        when(staffService.listItems("verified")).thenReturn(items);

        assertSame(items, controller.items("verified"));
    }

    @Test
    void verifyItemUsesCurrentStaff() {
        StaffVerifyRequest request = new StaffVerifyRequest("Checked");
        when(currentUser.require()).thenReturn(staff);

        controller.verifyItem(10L, request);

        verify(staffService).verifyItem(10L, request, staff);
    }

    @Test
    void updateStatusUsesCurrentStaff() {
        StaffStatusRequest request = new StaffStatusRequest(ItemStatus.VERIFIED, "Checked");
        when(currentUser.require()).thenReturn(staff);

        controller.updateStatus(10L, request);

        verify(staffService).updateItemStatus(10L, request, staff);
    }

    @Test
    void handoverItemUsesCurrentStaff() {
        StaffHandoverRequest request =
                new StaffHandoverRequest("Student", "student@test.com", "ID123", "Collected");
        when(currentUser.require()).thenReturn(staff);

        controller.handoverItem(10L, request);

        verify(staffService).completeItemHandover(10L, request, staff);
    }

    @Test
    void claimsReturnsAllClaims() {
        List<ClaimDto> claims = List.of();
        when(staffService.listClaims()).thenReturn(claims);

        assertSame(claims, controller.claims());
    }

    @Test
    void reviewClaimUsesCurrentStaff() {
        ClaimReviewRequest request = new ClaimReviewRequest(ClaimStatus.APPROVED, "Valid proof");
        when(currentUser.require()).thenReturn(staff);

        controller.reviewClaim(5L, request);

        verify(staffService).reviewClaim(5L, request, staff);
    }

    @Test
    void handoverClaimUsesCurrentStaff() {
        StaffHandoverRequest request =
                new StaffHandoverRequest("Student", "student@test.com", "ID123", "Collected");
        when(currentUser.require()).thenReturn(staff);

        controller.handoverClaim(5L, request);

        verify(staffService).handoverClaim(5L, request, staff);
    }

    @Test
    void handoversReturnsHandoverClaims() {
        List<ClaimDto> handovers = List.of();
        when(staffService.listHandovers()).thenReturn(handovers);

        assertSame(handovers, controller.handovers());
    }

    @Test
    void activityReturnsStaffActivityHistory() {
        List<ActivityLogDto> activity = List.of();
        when(staffService.getActivityHistory()).thenReturn(activity);

        assertSame(activity, controller.activity());
    }
}
