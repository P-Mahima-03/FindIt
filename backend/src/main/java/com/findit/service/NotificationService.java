package com.findit.service;

import com.findit.dto.RoleDtos.NotificationDto;
import com.findit.exception.ApiException;
import com.findit.model.Notification;
import com.findit.model.User;
import com.findit.repo.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository repo;

    public NotificationService(NotificationRepository repo) {
        this.repo = repo;
    }

    public void notifyUser(User user, String title, String message, String type, String entityType, Long entityId) {
        if (user == null) return;
        Notification n = new Notification();
        n.setUser(user);
        n.setTitle(title);
        n.setMessage(message != null && message.length() > 495 ? message.substring(0, 495) + "..." : message);
        n.setType(type != null ? type : "INFO");
        n.setRead(false);
        n.setEntityType(entityType);
        n.setEntityId(entityId);
        n.setCreatedAt(LocalDateTime.now());
        repo.save(n);
    }

    public List<NotificationDto> getMyNotifications(User user) {
        return repo.findTop20ByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(NotificationDto::from)
                .toList();
    }

    public long unreadCount(User user) {
        return repo.countByUserIdAndReadFalse(user.getId());
    }

    @Transactional
    public NotificationDto markRead(Long id, User user) {
        Notification n = repo.findById(id)
                .orElseThrow(() -> ApiException.notFound("Notification not found."));
        if (!n.getUser().getId().equals(user.getId())) {
            throw ApiException.forbidden("You cannot modify another user's notification.");
        }
        n.setRead(true);
        return NotificationDto.from(repo.save(n));
    }

    @Transactional
    public void markAllRead(User user) {
        List<Notification> list = repo.findTop20ByUserIdOrderByCreatedAtDesc(user.getId());
        for (Notification n : list) {
            if (!n.isRead()) {
                n.setRead(true);
                repo.save(n);
            }
        }
    }
}
