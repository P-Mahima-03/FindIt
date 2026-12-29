package com.findit.service;

import com.findit.model.ActivityLog;
import com.findit.model.User;
import com.findit.repo.ActivityLogRepository;
import org.springframework.stereotype.Service;

@Service
public class ActivityService {

    private final ActivityLogRepository repo;

    public ActivityService(ActivityLogRepository repo) {
        this.repo = repo;
    }

    public void log(User actor, String action, String entityType, Long entityId, String details) {
        ActivityLog entry = new ActivityLog();
        entry.setActorEmail(actor != null ? actor.getEmail() : "system@findit.app");
        entry.setActorName(actor != null ? actor.getFullName() : "System");
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetails(details != null && details.length() > 495 ? details.substring(0, 495) + "..." : details);
        repo.save(entry);
    }
}
