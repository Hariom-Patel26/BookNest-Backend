package com.booknest.notification.controller;

import com.booknest.notification.dto.request.CreateNotificationRequest;
import com.booknest.notification.dto.request.EmailAlertRequest;
import com.booknest.notification.dto.response.NotificationResponse;
import com.booknest.notification.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private static final String FIELD_MESSAGE = "message";

    private final NotificationService notificationService;

    @PostMapping
    public ResponseEntity<NotificationResponse> send(
            @Valid @RequestBody CreateNotificationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(NotificationResponse.from(
                notificationService.sendNotification(
                    request.getUserId(), request.getType(), request.getMessage())));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<NotificationResponse>> getByUser(
            @PathVariable int userId) {
        return ResponseEntity.ok(notificationService.getByUser(userId)
            .stream().map(NotificationResponse::from).toList());
    }

    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<Map<String,String>> markAsRead(@PathVariable int notificationId) {
        notificationService.markAsRead(notificationId);
        return ResponseEntity.ok(Map.of(FIELD_MESSAGE, "Notification marked as read"));
    }

    @PatchMapping("/user/{userId}/read-all")
    public ResponseEntity<Map<String,String>> markAllRead(@PathVariable int userId) {
        notificationService.markAllRead(userId);
        return ResponseEntity.ok(Map.of(FIELD_MESSAGE, "All notifications marked as read"));
    }

    @GetMapping("/user/{userId}/unread-count")
    public ResponseEntity<Map<String,Integer>> getUnreadCount(@PathVariable int userId) {
        return ResponseEntity.ok(Map.of("unreadCount", notificationService.getUnreadCount(userId)));
    }

    @DeleteMapping("/{notificationId}")
    public ResponseEntity<Map<String,String>> delete(@PathVariable int notificationId) {
        notificationService.deleteNotification(notificationId);
        return ResponseEntity.ok(Map.of(FIELD_MESSAGE, "Notification deleted"));
    }

    @PostMapping("/email")
    public ResponseEntity<Map<String,String>> sendEmail(
            @Valid @RequestBody EmailAlertRequest request) {
        notificationService.sendEmailAlert(
            request.getToEmail(), request.getSubject(), request.getBody());
        return ResponseEntity.ok(Map.of(FIELD_MESSAGE, "Email sent successfully"));
    }

    @GetMapping
    public ResponseEntity<List<NotificationResponse>> getAll() {
        return ResponseEntity.ok(notificationService.getAll()
            .stream().map(NotificationResponse::from).toList());
    }
}
