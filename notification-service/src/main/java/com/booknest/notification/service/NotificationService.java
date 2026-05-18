package com.booknest.notification.service;

import com.booknest.notification.entity.Notification;

import java.util.List;

public interface NotificationService {
    Notification sendNotification(int userId, String type, String message);
    void markAsRead(int notificationId);
    void markAllRead(int userId);
    List<Notification> getByUser(int userId);
    int getUnreadCount(int userId);
    void deleteNotification(int notificationId);
    void sendEmailAlert(String toEmail, String subject, String body);
    List<Notification> getAll();
}
