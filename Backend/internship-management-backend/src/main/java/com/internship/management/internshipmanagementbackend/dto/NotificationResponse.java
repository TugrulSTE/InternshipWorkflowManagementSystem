package com.internship.management.internshipmanagementbackend.dto;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class NotificationResponse {
	private Long notificationId;
	private String title;
	private String message;
	private String notificationType;
	private Boolean isRead;
	private LocalDateTime createdAt;
}

