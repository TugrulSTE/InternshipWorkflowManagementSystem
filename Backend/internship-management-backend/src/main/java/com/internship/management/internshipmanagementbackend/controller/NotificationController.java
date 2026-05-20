package com.internship.management.internshipmanagementbackend.controller;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.internship.management.internshipmanagementbackend.dto.NotificationResponse;
import com.internship.management.internshipmanagementbackend.model.Notification;
import com.internship.management.internshipmanagementbackend.repository.NotificationRepository;
import com.internship.management.internshipmanagementbackend.repository.UserRepository;
import com.internship.management.internshipmanagementbackend.service.NotificationService;

/**
 * Notification Controller: Bildirimleri yönet
 */
@RestController
@RequestMapping("/api/notifications")
@CrossOrigin(origins = "http://localhost:4200")
public class NotificationController {

	private final NotificationService notificationService;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;

    public NotificationController(NotificationService notificationService, UserRepository userRepository, NotificationRepository notificationRepository) {
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.notificationRepository = notificationRepository;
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
				.body(Map.of("message", "Error: " + e.getMessage()));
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
				.body(Map.of("message", "Error: " + e.getMessage()));
		}
	}

	/**
     * Admin paneli logları için tüm bildirimleri getir
     * GET /api/notifications/admin/all
     */
	@GetMapping("/admin/all")
    public ResponseEntity<List<NotificationResponse>> getAllNotifications() {
        List<NotificationResponse> responses = notificationService.findAll() // Servisindeki findAll metodunu kullanıyoruz
            .stream()
            .map(this::mapToResponse)
            .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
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
				"message", "Notification read",
				"notification", response
			));
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body(Map.of("message", "Error: " + e.getMessage()));
		}
	}

	/**
     * Admin paneli üzerinden manuel log kaydı oluştur
     * POST /api/notifications
     */
   @PostMapping
    public ResponseEntity<?> createNotification(@RequestBody Map<String, Object> payload) {
        try {
            Notification notification = new Notification();
            notification.setTitle((String) payload.get("title"));
            notification.setMessage((String) payload.get("message"));
            notification.setNotificationType((String) payload.get("notificationType"));
            notification.setCreatedAt(java.time.LocalDateTime.now());
            notification.setIsRead(false);

            // 1. ZORUNLU ALAN: user_id (recipient)
            // Eğer gelmediyse 1L (Admin) ID'sini zorla ata
            Long userId = payload.get("userId") != null ? Long.valueOf(payload.get("userId").toString()) : 1L;
            notification.setRecipient(userRepository.findById(userId)
                .orElse(userRepository.findAll().get(0))); // Admin yoksa ilk bulduğu kullanıcıyı ata

            // 2. ZORUNLU ALAN: Assessment (Eğer hata veriyorsa assessment_id 1 olanı ata)
            // Bu kısım veritabanındaki tablonun zorunluluklarına göre değişir
            // notification.setAssessment(assessmentRepository.findById(1L).orElse(null));

            Notification saved = notificationService.save(notification);
            return ResponseEntity.ok(mapToResponse(saved));
        } catch (Exception e) {
            // Hatanın ne olduğunu anlamak için printStackTrace yerine System.out kullan
            e.printStackTrace(); 
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("HATA: " + e.getMessage());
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

	/**
     * Tüm logları veritabanından sil
     * DELETE /api/notifications/clear
     */
    @DeleteMapping("/clear")
    @Transactional // Bu çok önemli, işlemin güvenli olmasını sağlar
    public ResponseEntity<Void> clearAllNotifications() {
        // deleteAll() yerine deleteAllInBatch() kullanıyoruz.
        // Bu, Foreign Key kısıtlamalarına takılmadan veritabanını temizler.
        notificationRepository.deleteAllInBatch(); 
        return ResponseEntity.noContent().build();
    }
}
