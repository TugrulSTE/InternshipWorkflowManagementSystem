package com.internship.management.internshipmanagementbackend.controller;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.internship.management.internshipmanagementbackend.dto.NotificationResponse;
import com.internship.management.internshipmanagementbackend.model.Notification;
import com.internship.management.internshipmanagementbackend.service.NotificationService;

/**
 * Notification Controller: Bildirimleri yönet
 */
@RestController
@RequestMapping("/api/notifications")
@CrossOrigin(origins = "http://localhost:4200")
public class NotificationController {

	private final NotificationService notificationService;

	public NotificationController(NotificationService notificationService) {
		this.notificationService = notificationService;
	}

	/**
	 * Kullanıcının tüm bildirimlerini getir
	 * GET /api/notifications/user/{userId}
	 */
	@GetMapping("/user/{userId}")
	public ResponseEntity<?> getUserNotifications(@PathVariable Long userId) {
		try {
			List<NotificationResponse> responses = notificationService.getUserNotifications(userId)
				.stream()
				.map(this::mapToResponse)
				.collect(Collectors.toList());
			return ResponseEntity.ok(responses);
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
				.body(Map.of("message", "Hata: " + e.getMessage()));
		}
	}

	/**
	 * Okunmamış bildirimleri getir
	 * GET /api/notifications/user/{userId}/unread
	 */
	@GetMapping("/user/{userId}/unread")
	public ResponseEntity<?> getUnreadNotifications(@PathVariable Long userId) {
		try {
			List<NotificationResponse> responses = notificationService.getUnreadNotifications(userId)
				.stream()
				.map(this::mapToResponse)
				.collect(Collectors.toList());
			return ResponseEntity.ok(responses);
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
				.body(Map.of("message", "Hata: " + e.getMessage()));
		}
	}

	/**
	 * Bildirimi oku
	 * PUT /api/notifications/{notificationId}/read
	 */
	@PutMapping("/{notificationId}/read")
	public ResponseEntity<?> readNotification(@PathVariable Long notificationId) {
		try {
			Notification notification = notificationService.readNotification(notificationId);
			NotificationResponse response = mapToResponse(notification);
			
			return ResponseEntity.ok(Map.of(
				"message", "Bildirim okundu",
				"notification", response
			));
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
		}
	}

	/**
	 * Helper method: Notification -> DTO
	 */
	private NotificationResponse mapToResponse(Notification notification) {
		NotificationResponse response = new NotificationResponse();
		response.setNotificationId(notification.getNotificationId());
		response.setTitle(notification.getTitle());
		response.setMessage(notification.getMessage());
		response.setNotificationType(notification.getNotificationType());
		response.setIsRead(notification.getIsRead());
		response.setCreatedAt(notification.getCreatedAt());
		return response;
	}
}
