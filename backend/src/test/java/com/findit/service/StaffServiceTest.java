package com.findit.service;

import com.findit.dto.RoleDtos.*;
import com.findit.exception.ApiException;
import com.findit.model.*;
import com.findit.repo.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StaffServiceTest {

    @Mock private ItemRepository items;
    @Mock private ClaimRepository claims;
    @Mock private ActivityLogRepository activityLogs;
    @Mock private ItemService itemService;
    @Mock private ActivityService activity;
    @Mock private NotificationService notifications;

    @InjectMocks private StaffService service;

    private User staff;
    private Item item;

    @BeforeEach
    void setUp() {
        staff = new User();
        staff.setFullName("Staff Member");
        item = mock(Item.class);
    }

    @Test
    void getStatsReturnsCorrectCounts() {
        Item pending = mock(Item.class);
        when(pending.isStaffVerified()).thenReturn(false);
        when(pending.getStatus()).thenReturn(ItemStatus.OPEN);
        when(pending.getType()).thenReturn(ItemType.FOUND);

        Item ready = mock(Item.class);
        when(ready.getStatus()).thenReturn(ItemStatus.READY_FOR_HANDOVER);

        when(items.findAll()).thenReturn(List.of(pending, ready));
        when(items.countByStaffVerifiedTrue()).thenReturn(3L);
        when(items.countByStatus(ItemStatus.HANDED_OVER)).thenReturn(2L);
        when(claims.countByStatus(ClaimStatus.PENDING)).thenReturn(4L);
        when(claims.countByStatus(ClaimStatus.APPROVED)).thenReturn(1L);

        StaffStatsDto result = service.getStats();

        assertEquals(2, result.pendingVerification());
        assertEquals(1, result.newlyReportedFound());
        assertEquals(3, result.verifiedItems());
        assertEquals(1, result.pendingHandovers());
        assertEquals(2, result.completedHandovers());
        assertEquals(4, result.pendingClaims());
        assertEquals(1, result.approvedClaimsAwaitingHandover());
        assertEquals(5, result.totalHandledByStaff());
    }

    @Test
    void listItemsReturnsAllItemsWhenFilterIsAll() {
        when(items.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(item));
        when(itemService.toDto(item)).thenReturn(null);

        List<?> result = service.listItems("all");

        assertEquals(1, result.size());
        verify(itemService).toDto(item);
    }

    @Test
    void listItemsFiltersVerifiedItems() {
        Item verified = mock(Item.class);
        Item unverified = mock(Item.class);

        when(verified.isStaffVerified()).thenReturn(true);
        when(unverified.isStaffVerified()).thenReturn(false);
        when(items.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(verified, unverified));
        when(itemService.toDto(verified)).thenReturn(null);

        List<?> result = service.listItems("verified");

        assertEquals(1, result.size());
        verify(itemService).toDto(verified);
        verify(itemService, never()).toDto(unverified);
    }

    @Test
    void verifyItemUpdatesVerificationDetails() {
        when(itemService.findItem(1L)).thenReturn(item);
        when(item.getStatus()).thenReturn(ItemStatus.OPEN);
        when(items.save(item)).thenReturn(item);
        when(item.getTitle()).thenReturn("Lost Phone");

        service.verifyItem(1L, new StaffVerifyRequest("  Checked  "), staff);

        verify(item).setStaffVerified(true);
        verify(item).setVerifiedBy(staff);
        verify(item).setAssignedStaff(staff);
        verify(item).setStaffNotes("Checked");
        verify(item).setStatus(ItemStatus.VERIFIED);
        verify(items).save(item);
        verify(activity).log(eq(staff), eq("ITEM_VERIFIED"), eq("ITEM"), any(), anyString());
    }

    @Test
    void verifyItemRejectsRestrictedItems() {
        when(itemService.findItem(1L)).thenReturn(item);
        when(item.getStatus()).thenReturn(ItemStatus.RESTRICTED);

        assertThrows(ApiException.class,
                () -> service.verifyItem(1L, new StaffVerifyRequest(null), staff));

        verify(items, never()).save(any());
    }

    @Test
    void updateItemStatusRejectsRestrictedTarget() {
        when(itemService.findItem(1L)).thenReturn(item);

        assertThrows(ApiException.class,
                () -> service.updateItemStatus(
                        1L, new StaffStatusRequest(ItemStatus.RESTRICTED, null), staff));

        verify(items, never()).save(any());
    }

    @Test
    void updateItemStatusRejectsInvalidTransition() {
        when(itemService.findItem(1L)).thenReturn(item);
        when(item.getStatus()).thenReturn(ItemStatus.OPEN);

        assertThrows(ApiException.class,
                () -> service.updateItemStatus(
                        1L, new StaffStatusRequest(ItemStatus.HANDED_OVER, null), staff));

        verify(items, never()).save(any());
    }

    @Test
    void updateItemStatusSavesValidTransition() {
        when(itemService.findItem(1L)).thenReturn(item);
        when(item.getStatus()).thenReturn(ItemStatus.OPEN);
        when(items.save(item)).thenReturn(item);
        when(item.getTitle()).thenReturn("Lost Phone");

        service.updateItemStatus(
                1L, new StaffStatusRequest(ItemStatus.VERIFIED, "  Checked  "), staff);

        verify(item).setStatus(ItemStatus.VERIFIED);
        verify(item).setStaffNotes("Checked");
        verify(item).setAssignedStaff(staff);
        verify(items).save(item);
        verify(activity).log(eq(staff), eq("ITEM_STATUS_UPDATED"), eq("ITEM"), any(), anyString());
    }
}
