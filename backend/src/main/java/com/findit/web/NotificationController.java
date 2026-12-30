package com.findit.web;

import com.findit.dto.RoleDtos.NotificationDto;
import com.findit.dto.ItemDtos.PageResponse;
import com.findit.security.CurrentUser;
import com.findit.service.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final CurrentUser currentUser;

    public NotificationController(NotificationService notificationService, CurrentUser currentUser) {
        this.notificationService = notificationService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<NotificationDto> list() {
        return notificationService.getMyNotifications(currentUser.require());
    }

    @GetMapping("/history")
    public PageResponse<NotificationDto> history(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="25") int size) {
        return notificationService.history(currentUser.require(),page,size);
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount() {
        return Map.of("count", notificationService.unreadCount(currentUser.require()));
    }

    @PatchMapping("/{id}/read")
    public NotificationDto markRead(@PathVariable Long id) {
        return notificationService.markRead(id, currentUser.require());
    }

    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllRead() {
        notificationService.markAllRead(currentUser.require());
    }
}
