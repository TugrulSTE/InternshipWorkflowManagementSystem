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
        notification.setTitle("Internship Application Approved ✅");
        notification.setMessage(
                "Congratulations! Your internship application at " + assessment.getApplication().getCompanyName() + 
                        " has been successfully approved. " +
                        (assessment.getCoordinatorComment() != null
                                ? "\n\nCoordinator Note: " + assessment.getCoordinatorComment()
                                : ""));
        notification.setNotificationType("APPROVED");
        notification.setCreatedAt(LocalDateTime.now());
        notification.setIsRead(false);
        notification.setAssessment(assessment);

        return notificationRepository.save(notification);
    }

    // NotificationService.java içine eklenecek
    public List<Notification> findAll() {
        return notificationRepository.findAll(); // Repository'deki gerçek findAll'ı çağırıyoruz
    }

	public Notification save(Notification notification) {
    return notificationRepository.save(notification);
}

    /**
     * Red bildirimi gönder
     */
    public Notification sendRejectionNotification(User recipient, Assessment assessment) {
        Notification notification = new Notification();
        notification.setRecipient(recipient);
        notification.setTitle("Internship Application Rejected ❌");
        notification.setMessage(
                "Unfortunately, your internship application at " + assessment.getApplication().getCompanyName() + 
                        " has been rejected. \n\n" +
                        "Reason for Rejection: " + assessment.getCoordinatorComment() +
                        "\n\nPlease re-apply after meeting the required conditions.");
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
        notification.setTitle("Internship Application - Automated Validation Failed");
        notification.setMessage(
                "Your application did not pass automated validation. Please resolve the following issues:\n\n" +
                        errors +
                        "\n\nIt is pending manual review by the coordinator.");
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
                .orElseThrow(() -> new RuntimeException("Notification not found"));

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