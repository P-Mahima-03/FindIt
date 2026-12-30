
package com.findit.service;

import com.findit.dto.RoleDtos.NotificationDto;
import com.findit.exception.ApiException;
import com.findit.model.Notification;
import com.findit.model.User;
import com.findit.repo.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock NotificationRepository repo;

    @InjectMocks NotificationService service;

    private User user(long id) {
        User user = new User();
        user.setFullName("Student");
        user.setEmail("student@test.com");
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    private Notification notification(long id, User user, boolean read) {
        Notification n = new Notification();
        ReflectionTestUtils.setField(n, "id", id);
        n.setUser(user);
        n.setTitle("Test notification");
        n.setMessage("Notification message");
        n.setType("INFO");
        n.setRead(read);
        n.setEntityType("ITEM");
        n.setEntityId(10L);
        return n;
    }

    @Test
    void notifyUserSavesNotification() {
        User user = user(1L);

        service.notifyUser(user, "New item", "Item reported", "ITEM", "ITEM", 10L);

        verify(repo).save(argThat(n ->
                n.getUser() == user &&
                n.getTitle().equals("New item") &&
                n.getMessage().equals("Item reported") &&
                n.getType().equals("ITEM") &&
                !n.isRead() &&
                n.getEntityId().equals(10L)
        ));
    }

    @Test
    void notifyUserIgnoresNullUser() {
        service.notifyUser(null, "Title", "Message", "INFO", "ITEM", 1L);

        verifyNoInteractions(repo);
    }

    @Test
    void notifyUserTruncatesLongMessage() {
        User user = user(1L);
        String message = "a".repeat(600);

        service.notifyUser(user, "Title", message, null, "ITEM", 1L);

        verify(repo).save(argThat(n ->
                n.getMessage().length() == 498 &&
                n.getMessage().endsWith("...") &&
                n.getType().equals("INFO")
        ));
    }

    @Test
    void getMyNotificationsReturnsDtos() {
        User user = user(1L);
        Notification n = notification(5L, user, false);

        when(repo.findTop20ByUserIdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of(n));

        List<NotificationDto> result = service.getMyNotifications(user);

        assertEquals(1, result.size());
        assertEquals(5L, result.get(0).id());
        assertEquals("Test notification", result.get(0).title());
        assertFalse(result.get(0).read());
    }

    @Test
    void unreadCountReturnsRepositoryCount() {
        User user = user(1L);
        when(repo.countByUserIdAndReadFalse(1L)).thenReturn(3L);

        assertEquals(3L, service.unreadCount(user));
    }

    @Test
    void markReadUpdatesNotification() {
        User user = user(1L);
        Notification n = notification(5L, user, false);

        when(repo.findById(5L)).thenReturn(Optional.of(n));
        when(repo.save(n)).thenReturn(n);

        NotificationDto result = service.markRead(5L, user);

        assertTrue(result.read());
        verify(repo).save(n);
    }

    @Test
    void markReadRejectsAnotherUsersNotification() {
        User owner = user(1L);
        User other = user(2L);
        Notification n = notification(5L, owner, false);

        when(repo.findById(5L)).thenReturn(Optional.of(n));

        assertThrows(ApiException.class, () -> service.markRead(5L, other));

        verify(repo, never()).save(any(Notification.class));
    }

    @Test
    void markAllReadUpdatesOnlyUnreadNotifications() {
        User user = user(1L);
        Notification unread = notification(5L, user, false);
        Notification alreadyRead = notification(6L, user, true);

        when(repo.findTop20ByUserIdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of(unread, alreadyRead));

        service.markAllRead(user);

        assertTrue(unread.isRead());
        assertTrue(alreadyRead.isRead());
        verify(repo, times(1)).save(unread);
    }
}
