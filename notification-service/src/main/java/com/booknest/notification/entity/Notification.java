package com.booknest.notification.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "notifications")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private int notificationId;

	@Column(nullable = false)
	private int userId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private NotificationType type;

	@Column(nullable = false, columnDefinition = "TEXT")
	private String message;

	@Builder.Default
	private boolean isRead = false;

	@Builder.Default
	private LocalDateTime createdAt = LocalDateTime.now();

	public enum NotificationType {
		ORDER_PLACED, ORDER_CONFIRMED, ORDER_DISPATCHED, ORDER_DELIVERED, ORDER_CANCELLED, PAYMENT_SUCCESS,
		PAYMENT_FAILED, LOW_STOCK_ALERT, NEW_ORDER_ALERT, GENERAL
	}
}
