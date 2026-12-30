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
class ModeratorServiceTest {

    @Mock private ItemRepository items;
    @Mock private ClaimRepository claims;
    @Mock private UserRepository users;
    @Mock private ActivityLogRepository activityLogs;
    @Mock private ItemService itemService;
    @Mock private ActivityService activity;
    @Mock private NotificationService notifications;

    @InjectMocks private ModeratorService service;

    private User moderator;
    private Item item;

    @BeforeEach
    void setUp() {
        moderator = new User();
        moderator.setFullName("Moderator");
        item = mock(Item.class);
    }

    @Test
    void getStatsReturnsModerationCounts() {
        when(items.countByFlaggedTrue()).thenReturn(2L);
        when(items.countByStatus(ItemStatus.RESTRICTED)).thenReturn(1L);
        when(items.countByModerationStatus(ModerationStatus.APPROVED)).thenReturn(3L);
        when(items.countByModerationStatus(ModerationStatus.REJECTED)).thenReturn(1L);
        when(claims.countByDisputedTrue()).thenReturn(2L);
        when(items.findAllByOrderByCreatedAtDesc()).thenReturn(List.of());
        when(users.findAll()).thenReturn(List.of());

        ModeratorStatsDto result = service.getStats();

        assertEquals(2, result.flaggedItems());
        assertEquals(1, result.restrictedItems());
        assertEquals(3, result.approvedModerations());
        assertEquals(1, result.rejectedModerations());
        assertEquals(2, result.disputedClaims());
        assertEquals(0, result.potentialDuplicates());
        assertEquals(0, result.usersWithFlags());
    }

    @Test
    void listItemsReturnsFlaggedItemsByDefault() {
        Item flagged = mock(Item.class);
        Item normal = mock(Item.class);

        when(flagged.isFlagged()).thenReturn(true);
        when(normal.isFlagged()).thenReturn(false);
        when(normal.getModerationStatus()).thenReturn(ModerationStatus.APPROVED);
        when(items.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(flagged, normal));
        when(itemService.toDto(flagged)).thenReturn(null);

        List<?> result = service.listItems(null);

        assertEquals(1, result.size());
        verify(itemService).toDto(flagged);
        verify(itemService, never()).toDto(normal);
    }

    @Test
    void listItemsFiltersRestrictedItems() {
        Item restricted = mock(Item.class);
        Item normal = mock(Item.class);

        when(restricted.getStatus()).thenReturn(ItemStatus.RESTRICTED);
        when(normal.getStatus()).thenReturn(ItemStatus.OPEN);
        when(normal.getModerationStatus()).thenReturn(ModerationStatus.APPROVED);
        when(items.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(restricted, normal));
        when(itemService.toDto(restricted)).thenReturn(null);

        List<?> result = service.listItems("restricted");

        assertEquals(1, result.size());
        verify(itemService).toDto(restricted);
        verify(itemService, never()).toDto(normal);
    }

    @Test
    void approveReviewClearsFlagAndUpdatesRestrictedItem() {
        when(itemService.findItem(1L)).thenReturn(item);
        when(item.getStatus()).thenReturn(ItemStatus.RESTRICTED);
        when(item.getTitle()).thenReturn("Lost Phone");
        when(items.save(item)).thenReturn(item);
        when(itemService.toDto(item)).thenReturn(null);

        service.reviewItem(1L, new ModerationReviewRequest(" approve ", " Valid report "), moderator);

        verify(item).setFlagged(false);
        verify(item).setFlagReason(null);
        verify(item).setModerationStatus(ModerationStatus.APPROVED);
        verify(item).setStatus(ItemStatus.OPEN);
        verify(item).setModerationNote("Valid report");
        verify(activity).log(eq(moderator), eq("MOD_APPROVE"), eq("ITEM"), any(), anyString());
        verify(notifications).notifyUser(any(), anyString(), anyString(), eq("MODERATION"), eq("ITEM"), any());
    }

    @Test
    void rejectReviewClosesItem() {
        when(itemService.findItem(1L)).thenReturn(item);
        when(item.getTitle()).thenReturn("Lost Phone");
        when(items.save(item)).thenReturn(item);
        when(itemService.toDto(item)).thenReturn(null);

        service.reviewItem(1L, new ModerationReviewRequest("REJECT", "Invalid details"), moderator);

        verify(item).setFlagged(true);
        verify(item).setModerationStatus(ModerationStatus.REJECTED);
        verify(item).setStatus(ItemStatus.CLOSED);
        verify(activity).log(eq(moderator), eq("MOD_REJECT"), eq("ITEM"), any(), anyString());
    }

    @Test
    void restrictReviewMarksItemRestricted() {
        when(itemService.findItem(1L)).thenReturn(item);
        when(item.getTitle()).thenReturn("Lost Phone");
        when(items.save(item)).thenReturn(item);
        when(itemService.toDto(item)).thenReturn(null);

        service.reviewItem(1L, new ModerationReviewRequest("RESTRICT", "Safety concern"), moderator);

        verify(item).setFlagged(true);
        verify(item).setModerationStatus(ModerationStatus.RESTRICTED);
        verify(item).setStatus(ItemStatus.RESTRICTED);
        verify(activity).log(eq(moderator), eq("MOD_RESTRICT"), eq("ITEM"), any(), anyString());
    }

    @Test
    void reviewItemRejectsInvalidDecision() {
        when(itemService.findItem(1L)).thenReturn(item);

        assertThrows(ApiException.class, () ->
                service.reviewItem(1L, new ModerationReviewRequest("INVALID", "Some reason"), moderator));

        verify(items, never()).save(any());
    }

    @Test
    void detectDuplicatesFindsMatchingReports() {
        Item first = mock(Item.class);
        Item second = mock(Item.class);

        when(first.getTitle()).thenReturn("Lost Samsung Phone");
        when(second.getTitle()).thenReturn("Lost Samsung Phone");
        when(first.getType()).thenReturn(ItemType.LOST);
        when(second.getType()).thenReturn(ItemType.LOST);
        when(first.getCategory()).thenReturn("Electronics");
        when(second.getCategory()).thenReturn("Electronics");
        when(items.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(first, second));
        when(itemService.toDto(first)).thenReturn(null);
        when(itemService.toDto(second)).thenReturn(null);

        List<DuplicateGroupDto> result = service.detectDuplicates();

        assertEquals(1, result.size());
        assertEquals(2, result.get(0).items().size());
    }
}
