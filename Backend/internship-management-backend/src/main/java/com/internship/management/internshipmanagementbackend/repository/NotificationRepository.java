package com.internship.management.internshipmanagementbackend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.internship.management.internshipmanagementbackend.model.Notification;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
	
	// Bir kullanıcıya ait tüm bildirimleri getir
	List<Notification> findByRecipientUserIdOrderByCreatedAtDesc(Long userId);

	// Okunmamış bildirimleri getir
	List<Notification> findByRecipientUserIdAndIsReadFalseOrderByCreatedAtDesc(Long userId);

	// Notification tipine göre ara
	List<Notification> findByRecipientUserIdAndNotificationTypeOrderByCreatedAtDesc(Long userId, String type);
}

