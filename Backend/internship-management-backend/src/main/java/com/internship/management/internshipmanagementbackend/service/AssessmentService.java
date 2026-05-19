package com.internship.management.internshipmanagementbackend.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.internship.management.internshipmanagementbackend.model.Assessment;
import com.internship.management.internshipmanagementbackend.model.Internship_Application;
import com.internship.management.internshipmanagementbackend.repository.AssessmentRepository;
import com.internship.management.internshipmanagementbackend.repository.InternshipApplicationRepository;
import com.internship.management.internshipmanagementbackend.validation.InternshipValidationRuleEngine;
import com.internship.management.internshipmanagementbackend.validation.ValidationResult;

/**
 * Assessment Service: Staj başvurusunu değerlendirir ve onaylar/reddeder
 */
@Service
@Transactional
public class AssessmentService {

	private final AssessmentRepository assessmentRepository;
	private final InternshipApplicationRepository applicationRepository;
	private final InternshipValidationRuleEngine validationRuleEngine;
	private final NotificationService notificationService;
	private final SupervisorTokenService supervisorTokenService;

	public AssessmentService(
		AssessmentRepository assessmentRepository,
		InternshipApplicationRepository applicationRepository,
		InternshipValidationRuleEngine validationRuleEngine,
		NotificationService notificationService,
		SupervisorTokenService supervisorTokenService
	) {
		this.assessmentRepository = assessmentRepository;
		this.applicationRepository = applicationRepository;
		this.validationRuleEngine = validationRuleEngine;
		this.notificationService = notificationService;
		this.supervisorTokenService = supervisorTokenService;
	}

	/**
	 * 1. ADIM: Öğrenci başvuru gönderdiğinde Assessment oluş ve otomatik doğrula
	 */
	public Assessment createAndValidateAssessment(Long applicationId) {
		Internship_Application application = applicationRepository.findById(applicationId)
			.orElseThrow(() -> new NoSuchElementException("Başvuru bulunamadı"));

		// Rule Engine ile doğrula
		ValidationResult validationResult = validationRuleEngine.validateApplication(application);

		// Assessment oluştur
		Assessment assessment = new Assessment();
		assessment.setApplication(application);
		assessment.setStatus("PENDING_REVIEW"); // Coordinator incelemeyi beklemeye alıyor
		assessment.setCreatedAt(LocalDateTime.now());
		assessment.setValidationErrors(validationResult.getErrors());
		assessment.setIsAutomaticallyValidated(validationResult.isValid());
		
		// Başvuru statüsünü güncelle
		if (validationResult.isValid()) {
			application.setStatus("AUTOMATICALLY_VALIDATED");
		} else {
			application.setStatus("VALIDATION_FAILED");
		}

		applicationRepository.save(application);
		return assessmentRepository.save(assessment);
	}

	/**
	 * 2. ADIM: Coordinator'ün incelemesi gereken başvuruları listele
	 */
	public List<Assessment> getPendingAssessmentsForReview() {
		return assessmentRepository.findByStatusAndCoordinatorIsNullOrderByCreatedAtAsc("PENDING_REVIEW");
	}

	/**
	 * 3. ADIM: Coordinator onayladı
	 */
	public AssessmentApprovalResult approveAssessment(Long assessmentId, String coordinatorComment, Long coordinatorId) {
		Assessment assessment = assessmentRepository.findById(assessmentId)
			.orElseThrow(() -> new NoSuchElementException("Assessment bulunamadı"));

		assessment.setStatus("APPROVED");
		assessment.setCoordinatorComment(coordinatorComment);
		assessment.setReviewedAt(LocalDateTime.now());

		// Application statüsünü güncelle
		Internship_Application application = assessment.getApplication();
		application.setStatus("APPROVED");
		applicationRepository.save(application);

		Assessment savedAssessment = assessmentRepository.save(assessment);

		// Öğrenciye onay bildirimi gönder
		notificationService.sendApprovalNotification(application.getStudent(), assessment);

		SupervisorTokenService.IssuedSupervisorToken supervisorToken = supervisorTokenService.issueToken(application);

		return new AssessmentApprovalResult(savedAssessment, supervisorToken);
	}

	/**
	 * 4. ADIM: Coordinator reddetti
	 */
	public Assessment rejectAssessment(Long assessmentId, String rejectionReason, Long coordinatorId) {
		Assessment assessment = assessmentRepository.findById(assessmentId)
			.orElseThrow(() -> new NoSuchElementException("Assessment bulunamadı"));

		assessment.setStatus("REJECTED");
		assessment.setCoordinatorComment(rejectionReason);
		assessment.setReviewedAt(LocalDateTime.now());

		// Application statüsünü güncelle
		Internship_Application application = assessment.getApplication();
		application.setStatus("REJECTED");
		applicationRepository.save(application);

		Assessment savedAssessment = assessmentRepository.save(assessment);

		// Öğrenciye ret bildirimi gönder
		notificationService.sendRejectionNotification(application.getStudent(), assessment);

		return savedAssessment;
	}

	/**
	 * Öğrencinin assessment geçmişini getir
	 */
	public List<Assessment> getStudentAssessments(Long studentId) {
		return assessmentRepository.findByApplicationStudentUserIdOrderByCreatedAtDesc(studentId);
	}

	/**
	 * Coordinator'ün incelediği assessment'ları getir
	 */
	public List<Assessment> getCoordinatorReviewedAssessments(Long coordinatorId, String status) {
		return assessmentRepository.findByCoordinatorUserIdAndStatusOrderByReviewedAtDesc(coordinatorId, status);
	}

	public Assessment getAssessmentById(Long assessmentId) {
		return assessmentRepository.findById(assessmentId)
			.orElseThrow(() -> new NoSuchElementException("Assessment bulunamadı"));
	}

	public record AssessmentApprovalResult(
		Assessment assessment,
		SupervisorTokenService.IssuedSupervisorToken supervisorToken
	) {
	}
}
