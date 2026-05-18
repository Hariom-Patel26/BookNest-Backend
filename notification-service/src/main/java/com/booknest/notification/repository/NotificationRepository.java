package com.booknest.notification.repository;

import com.booknest.notification.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Integer> {

    List<Notification> findByUserId(int userId);

    List<Notification> findByUserIdAndIsRead(int userId, boolean isRead);

    int countByUserIdAndIsRead(int userId, boolean isRead);

    List<Notification> findByType(Notification.NotificationType type);

    void deleteByNotificationId(int notificationId);
}
