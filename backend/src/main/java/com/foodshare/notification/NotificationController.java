package com.foodshare.notification;

import com.foodshare.auth.CustomUserDetails;
import com.foodshare.common.PagedResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {
    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<PagedResponse<NotificationService.NotificationDto>> list(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(notificationService.getMyNotifications(user.getUserId(), page, size));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> unreadCount(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(Map.of("unreadCount", notificationService.getUnreadCount(user.getUserId())));
    }

    @PostMapping("/{id}/read")
    public ResponseEntity<Void> markRead(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long id) {
        notificationService.markAsRead(user.getUserId(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/read-all")
    public ResponseEntity<Void> markAllRead(@AuthenticationPrincipal CustomUserDetails user) {
        notificationService.markAllAsRead(user.getUserId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/preferences")
    public ResponseEntity<NotificationService.PreferenceDto> getPrefs(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(notificationService.getPreferences(user.getUserId()));
    }

    @PutMapping("/preferences")
    public ResponseEntity<NotificationService.PreferenceDto> updatePrefs(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestBody NotificationService.PreferenceDto dto) {
        return ResponseEntity.ok(notificationService.updatePreferences(user.getUserId(), dto));
    }
}
