package com.findit.web;

import com.findit.dto.ItemDtos.PageResponse;
import com.findit.dto.RoleDtos.NotificationDto;
import com.findit.model.User;
import com.findit.security.CurrentUser;
import com.findit.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationControllerTest {

    @Mock
    private NotificationService notificationService;

    @Mock
    private CurrentUser currentUser;

    @Mock
    private User user;

    @InjectMocks
    private NotificationController notificationController;

    @Test
    void listReturnsCurrentUsersNotifications() {
        List<NotificationDto> expected = List.of(mock(NotificationDto.class));
        when(currentUser.require()).thenReturn(user);
        when(notificationService.getMyNotifications(user)).thenReturn(expected);

        assertSame(expected, notificationController.list());

        verify(notificationService).getMyNotifications(user);
    }

    @Test
    void historyPassesPaginationAndCurrentUser() {
        PageResponse<NotificationDto> expected =
                new PageResponse<>(List.of(), 0, 25, 0, 0, true, true);
        when(currentUser.require()).thenReturn(user);
        when(notificationService.history(user, 2, 10)).thenReturn(expected);

        assertSame(expected, notificationController.history(2, 10));

        verify(notificationService).history(user, 2, 10);
    }

    @Test
    void unreadCountReturnsCountInMap() {
        when(currentUser.require()).thenReturn(user);
        when(notificationService.unreadCount(user)).thenReturn(7L);

        assertEquals(Map.of("count", 7L), notificationController.unreadCount());

        verify(notificationService).unreadCount(user);
    }

    @Test
    void markReadPassesIdAndCurrentUser() {
        NotificationDto expected = mock(NotificationDto.class);
        when(currentUser.require()).thenReturn(user);
        when(notificationService.markRead(15L, user)).thenReturn(expected);

        assertSame(expected, notificationController.markRead(15L));

        verify(notificationService).markRead(15L, user);
    }

    @Test
    void markAllReadUsesCurrentUser() {
        when(currentUser.require()).thenReturn(user);

        assertDoesNotThrow(() -> notificationController.markAllRead());

        verify(notificationService).markAllRead(user);
    }
}
