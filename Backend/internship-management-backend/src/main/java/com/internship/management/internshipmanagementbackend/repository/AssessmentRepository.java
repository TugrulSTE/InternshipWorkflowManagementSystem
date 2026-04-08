package com.internship.management.internshipmanagementbackend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.internship.management.internshipmanagementbackend.model.Assessment;

public interface AssessmentRepository extends JpaRepository<Assessment, Long> {
	
	// Bir başvurunun assessment'ını bul
	Optional<Assessment> findByApplicationApplicationId(Long applicationId);

	// Coordinator'ün gözden geçirmesi gereken tüm assessment'ları bul
	List<Assessment> findByStatusAndCoordinatorIsNullOrderByCreatedAtAsc(String status);

	// Coordinator tarafından gözden geçirilen assessment'ları bul
	List<Assessment> findByCoordinatorUserIdAndStatusOrderByReviewedAtDesc(Long coordinatorId, String status);

	// Öğrencinin tüm assessment'larını bul
	List<Assessment> findByApplicationStudentUserIdOrderByCreatedAtDesc(Long studentId);
}
