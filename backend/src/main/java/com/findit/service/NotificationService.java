package com.findit.service;

import com.findit.dto.RoleDtos.NotificationDto;
import com.findit.dto.ItemDtos.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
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

    @Transactional(readOnly = true)
    public PageResponse<NotificationDto> history(User user, int page, int size) {
        var request = PageRequest.of(Math.max(0,page), Math.min(100,Math.max(1,size)), Sort.by(Sort.Direction.DESC,"createdAt","id"));
        Page<Notification> result=repo.findByUserId(user.getId(),request);
        return new PageResponse<>(result.getContent().stream().map(NotificationDto::from).toList(),result.getNumber(),result.getSize(),result.getTotalElements(),result.getTotalPages(),result.isFirst(),result.isLast());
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
