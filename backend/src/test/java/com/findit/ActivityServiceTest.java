package com.findit;

import com.findit.model.ActivityLog;
import com.findit.model.User;
import com.findit.repo.ActivityLogRepository;
import com.findit.service.ActivityService;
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

    @Mock
    ActivityLogRepository repository;

    @InjectMocks
    ActivityService activityService;

    @Test
    void logStoresUserActivity() {
        User user = new User();
        user.setEmail("student@example.com");
        user.setFullName("Test Student");

        activityService.log(user, "ITEM_CREATED", "ITEM", 10L, "Item created");

        ArgumentCaptor<ActivityLog> captor =
                ArgumentCaptor.forClass(ActivityLog.class);
        verify(repository).save(captor.capture());

        ActivityLog saved = captor.getValue();
        assertEquals("student@example.com", saved.getActorEmail());
        assertEquals("Test Student", saved.getActorName());
        assertEquals("ITEM_CREATED", saved.getAction());
        assertEquals("ITEM", saved.getEntityType());
        assertEquals(10L, saved.getEntityId());
        assertEquals("Item created", saved.getDetails());
        assertNotNull(saved.getCreatedAt());
    }

    @Test
    void logUsesSystemIdentityWhenActorIsNull() {
        activityService.log(null, "SYSTEM_EVENT", "SYSTEM", null, "System activity");

        ArgumentCaptor<ActivityLog> captor =
                ArgumentCaptor.forClass(ActivityLog.class);
        verify(repository).save(captor.capture());

        ActivityLog saved = captor.getValue();
        assertEquals("system@findit.app", saved.getActorEmail());
        assertEquals("System", saved.getActorName());
        assertNull(saved.getEntityId());
    }

    @Test
    void logTruncatesDetailsLongerThan495Characters() {
        User user = new User();
        user.setEmail("student@example.com");
        user.setFullName("Test Student");

        String details = "A".repeat(500);

        activityService.log(user, "ITEM_UPDATED", "ITEM", 5L, details);

        ArgumentCaptor<ActivityLog> captor =
                ArgumentCaptor.forClass(ActivityLog.class);
        verify(repository).save(captor.capture());

        String savedDetails = captor.getValue().getDetails();
        assertEquals(498, savedDetails.length());
        assertTrue(savedDetails.endsWith("..."));
        assertEquals("A".repeat(495) + "...", savedDetails);
    }

    @Test
    void logPreservesDetailsWithinLimit() {
        User user = new User();
        user.setEmail("student@example.com");
        user.setFullName("Test Student");

        String details = "A".repeat(495);

        activityService.log(user, "ITEM_UPDATED", "ITEM", 5L, details);

        ArgumentCaptor<ActivityLog> captor =
                ArgumentCaptor.forClass(ActivityLog.class);
        verify(repository).save(captor.capture());

        assertEquals(details, captor.getValue().getDetails());
    }

    @Test
    void logAcceptsNullDetails() {
        User user = new User();
        user.setEmail("student@example.com");
        user.setFullName("Test Student");

        activityService.log(user, "PROFILE_UPDATED", "USER", 3L, null);

        ArgumentCaptor<ActivityLog> captor =
                ArgumentCaptor.forClass(ActivityLog.class);
        verify(repository).save(captor.capture());

        assertNull(captor.getValue().getDetails());
    }
}
