package com.findit.service;

import com.findit.model.ActivityLog;
import com.findit.model.User;
import com.findit.repo.ActivityLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ActivityServiceTest {

    @Mock ActivityLogRepository repo;

    @InjectMocks ActivityService service;

    @Test
    void logStoresActorAndActivityDetails() {
        User user = new User();
        user.setEmail("user@example.com");
        user.setFullName("Test User");

        service.log(user, "ITEM_CREATED", "ITEM", 10L, "New item");

        ArgumentCaptor<ActivityLog> captor =
                ArgumentCaptor.forClass(ActivityLog.class);
        verify(repo).save(captor.capture());

        ActivityLog entry = captor.getValue();
        assertEquals("user@example.com", entry.getActorEmail());
        assertEquals("Test User", entry.getActorName());
        assertEquals("ITEM_CREATED", entry.getAction());
        assertEquals("ITEM", entry.getEntityType());
        assertEquals(10L, entry.getEntityId());
        assertEquals("New item", entry.getDetails());
    }

    @Test
    void logUsesSystemIdentityWhenActorIsNull() {
        service.log(null, "CLEANUP", "SYSTEM", null, "Scheduled cleanup");

        ArgumentCaptor<ActivityLog> captor =
                ArgumentCaptor.forClass(ActivityLog.class);
        verify(repo).save(captor.capture());

        assertEquals("system@findit.app", captor.getValue().getActorEmail());
        assertEquals("System", captor.getValue().getActorName());
    }

    @Test
    void logTruncatesDetailsLongerThan495Characters() {
        User user = new User();
        String details = "a".repeat(500);

        service.log(user, "UPDATE", "ITEM", 5L, details);

        ArgumentCaptor<ActivityLog> captor =
                ArgumentCaptor.forClass(ActivityLog.class);
        verify(repo).save(captor.capture());

        assertEquals(498, captor.getValue().getDetails().length());
        assertEquals("...", captor.getValue().getDetails().substring(495));
    }

    @Test
    void logPreservesNullDetails() {
        service.log(null, "DELETE", "ITEM", 8L, null);

        ArgumentCaptor<ActivityLog> captor =
                ArgumentCaptor.forClass(ActivityLog.class);
        verify(repo).save(captor.capture());

        assertNull(captor.getValue().getDetails());
    }
}
