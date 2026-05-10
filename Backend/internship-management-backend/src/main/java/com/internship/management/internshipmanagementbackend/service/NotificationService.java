package com.internship.management.internshipmanagementbackend.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.internship.management.internshipmanagementbackend.model.Assessment;
import com.internship.management.internshipmanagementbackend.model.Notification;
import com.internship.management.internshipmanagementbackend.model.User;
import com.internship.management.internshipmanagementbackend.repository.NotificationRepository;

/**
 * Notification Service: Öğrencilere bildirim gönder
 */
@Service
@Transactional
public class NotificationService {

	private final NotificationRepository notificationRepository;

	public NotificationService(NotificationRepository notificationRepository) {
		this.notificationRepository = notificationRepository;
	}

	/**
	 * Onay bildirimi gönder
	 */
	public Notification sendApprovalNotification(User recipient, Assessment assessment) {
		Notification notification = new Notification();
		notification.setRecipient(recipient);
		notification.setTitle("Staj Başvurusu Onaylandı ✅");
		notification.setMessage(
			"Tebrikler! " + assessment.getApplication().getCompanyName() + " şirketindeki " +
			"staj başvurunuz başarılı bir şekilde onaylanmıştır. " +
			(assessment.getCoordinatorComment() != null ? "\n\nKoordinator Notu: " + assessment.getCoordinatorComment() : "")
		);
		notification.setNotificationType("APPROVED");
		notification.setCreatedAt(LocalDateTime.now());
		notification.setIsRead(false);
		notification.setAssessment(assessment);

		return notificationRepository.save(notification);
	}

	/**
	 * Red bildirimi gönder
	 */
	public Notification sendRejectionNotification(User recipient, Assessment assessment) {
		Notification notification = new Notification();
		notification.setRecipient(recipient);
		notification.setTitle("Staj Başvurusu Reddedildi ❌");
		notification.setMessage(
			"Maalesef " + assessment.getApplication().getCompanyName() + " şirketindeki " +
			"staj başvurunuz reddedilmiştir. \n\n" +
			"Red Nedeni: " + assessment.getCoordinatorComment() +
			"\n\nLütfen şartları karşıladıktan sonra tekrar başvuru yapınız."
		);
		notification.setNotificationType("REJECTED");
		notification.setCreatedAt(LocalDateTime.now());
		notification.setIsRead(false);
		notification.setAssessment(assessment);

		return notificationRepository.save(notification);
	}

	/**
	 * Doğrulama başarısız bildirimi gönder
	 */
	public Notification sendValidationFailureNotification(User recipient, Assessment assessment) {
		String errors = String.join(", ", assessment.getValidationErrors());
		
		Notification notification = new Notification();
		notification.setRecipient(recipient);
		notification.setTitle("Staj Başvurusu - Otomatik Doğrulama Başarısız");
		notification.setMessage(
			"Başvurunuz otomatik doğrulamayı geçememiştir. Lütfen aşağıdaki hataları düzeltiniz:\n\n" +
			errors +
			"\n\nKoordinator tarafından manuel olarak incelenmek üzere kuyrukta beklenmektedir."
		);
		notification.setNotificationType("PENDING");
		notification.setCreatedAt(LocalDateTime.now());
		notification.setIsRead(false);
		notification.setAssessment(assessment);

		return notificationRepository.save(notification);
	}

	/**
	 * Bildirim oku
	 */
	public Notification readNotification(Long notificationId) {
		Notification notification = notificationRepository.findById(notificationId)
			.orElseThrow(() -> new RuntimeException("Bildirim bulunamadı"));
		
		notification.setIsRead(true);
		return notificationRepository.save(notification);
	}

	/**
	 * Kullanıcının tüm bildirimleri
	 */
	@Transactional(readOnly = true)
	public List<Notification> getUserNotifications(Long userId) {
		return notificationRepository.findByRecipientUserIdOrderByCreatedAtDesc(userId);
	}

	/**
	 * Kullanıcının okunmamis bildirimleri
	 */
	@Transactional(readOnly = true)
	public List<Notification> getUnreadNotifications(Long userId) {
		return notificationRepository.findByRecipientUserIdAndIsReadFalseOrderByCreatedAtDesc(userId);
	}
}

