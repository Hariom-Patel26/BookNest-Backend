package com.booknest.notification.dto.response;

import com.booknest.notification.entity.Notification;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationResponse {
	private int notificationId;
	private int userId;
	private String type;
	private String message;
	private boolean isRead;
	private LocalDateTime createdAt;

	public static NotificationResponse from(Notification n) {
		return NotificationResponse.builder().notificationId(n.getNotificationId()).userId(n.getUserId())
				.type(n.getType().name()).message(n.getMessage()).isRead(n.isRead()).createdAt(n.getCreatedAt())
				.build();
	}
}
