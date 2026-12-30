package com.findit.service;

import com.findit.dto.RoleDtos.StaffHandoverRequest;
import com.findit.exception.ApiException;
import com.findit.model.*;
import com.findit.repo.ActivityLogRepository;
import com.findit.repo.ClaimRepository;
import com.findit.repo.ItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StaffServiceHandoverTest {

    @Mock private ItemRepository items;
    @Mock private ClaimRepository claims;
    @Mock private ActivityLogRepository activityLogs;
    @Mock private ItemService itemService;
    @Mock private ActivityService activity;
    @Mock private NotificationService notifications;

    @InjectMocks
    private StaffService service;

    private User staff;
    private Item item;
    private StaffHandoverRequest request;

    @BeforeEach
    void setUp() {
        staff = new User();
        staff.setFullName("Staff Member");

        item = mock(Item.class);
        request = new StaffHandoverRequest(
                "  Alex Kumar  ",
                "  alex@example.com  ",
                "  ST12345  ",
                "  ID verified  "
        );

        when(itemService.findItem(1L)).thenReturn(item);
    }

    private void prepareValidItem() {
        when(item.getStatus()).thenReturn(ItemStatus.VERIFIED);
        when(item.getVerifiedBy()).thenReturn(null);
        when(item.getTitle()).thenReturn("Lost Phone");
        when(items.save(any(Item.class))).thenReturn(item);
    }

    @Test
    void completeItemHandoverUpdatesDetailsAndLogsActivity() {
        prepareValidItem();

        service.completeItemHandover(1L, request, staff);

        verify(item).setStatus(ItemStatus.HANDED_OVER);
        verify(item).setStaffVerified(true);
        verify(item).setHandoverToName("Alex Kumar");
        verify(item).setHandoverToEmail("alex@example.com");
        verify(item).setHandoverStudentId("ST12345");
        verify(item).setHandoverNote("ID verified");
        verify(item).setHandoverBy(staff);
        verify(item).setAssignedStaff(staff);
        verify(item).setVerifiedBy(staff);
        verify(items).save(item);
        verify(activity).log(
                eq(staff), eq("ITEM_HANDED_OVER"), eq("ITEM"),
                any(), anyString()
        );
    }

    @Test
    void completeItemHandoverRejectsRestrictedItems() {
        when(item.getStatus()).thenReturn(ItemStatus.RESTRICTED);

        assertThrows(
                ApiException.class,
                () -> service.completeItemHandover(1L, request, staff)
        );

        verify(items, never()).save(any(Item.class));
    }

    @Test
    void completeItemHandoverRejectsAlreadyHandedOverItems() {
        when(item.getStatus()).thenReturn(ItemStatus.HANDED_OVER);

        assertThrows(
                ApiException.class,
                () -> service.completeItemHandover(1L, request, staff)
        );

        verify(items, never()).save(any(Item.class));
    }

    @Test
    void completeItemHandoverConvertsBlankOptionalFieldsToNull() {
        prepareValidItem();

        StaffHandoverRequest blankFields = new StaffHandoverRequest(
                "Alex Kumar", "   ", "ST12345", "   "
        );

        service.completeItemHandover(1L, blankFields, staff);

        verify(item).setHandoverToEmail(null);
        verify(item).setHandoverNote(null);
        verify(items).save(item);
    }
}
