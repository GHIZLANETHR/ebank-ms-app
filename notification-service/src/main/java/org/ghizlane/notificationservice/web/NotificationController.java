package org.ghizlane.notificationservice.web;

import org.ghizlane.notificationservice.entities.Notification;
import org.ghizlane.notificationservice.services.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Notifications du client connecté : il ne voit que les siennes. */
@RestController
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping("/me")
    public List<Notification> myNotifications(@AuthenticationPrincipal Jwt jwt) {
        return service.myNotifications(jwt.getSubject());
    }

    @GetMapping("/me/unread-count")
    public Map<String, Long> unreadCount(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("count", service.unreadCount(jwt.getSubject()));
    }

    @PatchMapping("/{id}/read")
    public Notification markAsRead(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.markAsRead(id, jwt.getSubject());
    }

    @PatchMapping("/me/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllAsRead(@AuthenticationPrincipal Jwt jwt) {
        service.markAllAsRead(jwt.getSubject());
    }
}
