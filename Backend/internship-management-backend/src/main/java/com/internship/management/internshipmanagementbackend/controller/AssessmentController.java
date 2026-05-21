package com.internship.management.internshipmanagementbackend.controller;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.internship.management.internshipmanagementbackend.dto.AssessmentDecisionRequest;
import com.internship.management.internshipmanagementbackend.dto.AssessmentResponse;
import com.internship.management.internshipmanagementbackend.dto.SupervisorDocumentDraftResponse;
import com.internship.management.internshipmanagementbackend.model.Assessment;
import com.internship.management.internshipmanagementbackend.model.Company_Evaluation;
import com.internship.management.internshipmanagementbackend.model.Internship_Application;
import com.internship.management.internshipmanagementbackend.model.Student;
import com.internship.management.internshipmanagementbackend.service.AssessmentService;
import com.internship.management.internshipmanagementbackend.service.SupervisorEvaluationPdfService;
import com.internship.management.internshipmanagementbackend.service.SupervisorEvaluationPdfService.SupervisorEvaluationPdf;

/**
 * Assessment Controller: Staj başvurusu değerlendirme endpoint'leri
 */
@RestController
@RequestMapping("/api/assessments")
@CrossOrigin(origins = "http://localhost:4200")
public class AssessmentController {

	private final AssessmentService assessmentService;
	private final SupervisorEvaluationPdfService supervisorEvaluationPdfService;

	public AssessmentController(
		AssessmentService assessmentService,
		SupervisorEvaluationPdfService supervisorEvaluationPdfService
	) {
		this.assessmentService = assessmentService;
		this.supervisorEvaluationPdfService = supervisorEvaluationPdfService;
	}

	/**
	 * 1. Öğrenci başvuru gönderdiğinde: Yeni Assessment oluştur ve otomatik doğrula
	 * POST /api/assessments/create/{applicationId}
	 */
	@PostMapping("/create/{applicationId}")
	public ResponseEntity<?> createAndValidateAssessment(@PathVariable Long applicationId) {
		try {
			Assessment assessment = assessmentService.createAndValidateAssessment(applicationId);
			AssessmentResponse response = mapToResponse(assessment);
			
			if (assessment.getIsAutomaticallyValidated()) {
				return ResponseEntity.ok()
					.body(Map.of(
						"message", "Başvuru otomatik doğrulamayı geçti. Koordinatör incelemesini beklemiştir.",
						"assessment", response,
						"status", "APPROVED"
					));
			} else {
				return ResponseEntity.status(HttpStatus.BAD_REQUEST)
					.body(Map.of(
						"message", "Başvuru otomatik doğrulamayı geçememiştir. Hataları düzeltiniz.",
						"assessment", response,
						"status", "VALIDATION_FAILED",
						"errors", assessment.getValidationErrors()
					));
			}
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
		}
	}

	/**
	 * 2. Coordinator: Gözden geçirilmesi gereken başvuruları listele
	 * GET /api/assessments/pending-review
	 */
	@GetMapping("/pending-review")
	public ResponseEntity<?> getPendingAssessmentsForReview() {
		try {
			List<Assessment> assessments = assessmentService.getPendingAssessmentsForReview();
			List<AssessmentResponse> responses = assessments.stream()
				.map(this::mapToResponse)
				.collect(Collectors.toList());
			
			return ResponseEntity.ok(Map.of(
				"total", responses.size(),
				"assessments", responses
			));
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
				.body(Map.of("message", "Hata: " + e.getMessage()));
		}
	}

	/**
	 * 3. Coordinator: Assessment'ı ONAYLA
	 * PUT /api/assessments/{assessmentId}/approve
	 */
	@PutMapping("/{assessmentId}/approve")
	public ResponseEntity<?> approveAssessment(
		@PathVariable Long assessmentId,
		@RequestBody AssessmentDecisionRequest request,
		@RequestParam Long coordinatorId
	) {
		try {
			Assessment assessment = assessmentService.approveAssessment(
				assessmentId, 
				request.getCoordinatorComment(), 
				coordinatorId
			);
			
			return ResponseEntity.ok(Map.of(
				"message", "Başvuru başarıyla onaylanmıştır. Öğrenciye bildirim gönderilmiştir.",
				"assessment", mapToResponse(assessment)
			));
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
		}
	}

	/**
	 * 4. Coordinator: Assessment'ı REDDET
	 * PUT /api/assessments/{assessmentId}/reject
	 */
	@PutMapping("/{assessmentId}/reject")
	public ResponseEntity<?> rejectAssessment(
		@PathVariable Long assessmentId,
		@RequestBody AssessmentDecisionRequest request,
		@RequestParam Long coordinatorId
	) {
		try {
			Assessment assessment = assessmentService.rejectAssessment(
				assessmentId, 
				request.getCoordinatorComment(), 
				coordinatorId
			);
			
			return ResponseEntity.ok(Map.of(
				"message", "Başvuru reddedilmiştir. Öğrenciye bildirim gönderilmiştir.",
				"assessment", mapToResponse(assessment)
			));
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
		}
	}

	/**
	 * 5. Öğrenci: Kendi Assessment'larını görüntüle
	 * GET /api/assessments/student/{studentId}
	 */
	@GetMapping("/student/{studentId}")
	public ResponseEntity<?> getStudentAssessments(@PathVariable Long studentId) {
		try {
			List<Assessment> assessments = assessmentService.getStudentAssessments(studentId);
			List<AssessmentResponse> responses = assessments.stream()
				.map(this::mapToResponse)
				.collect(Collectors.toList());
			
			return ResponseEntity.ok(responses);
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
				.body(Map.of("message", "Hata: " + e.getMessage()));
		}
	}

	/**
     * Helper method: Assessment -> DTO
     */
    private AssessmentResponse mapToResponse(Assessment assessment) {
        AssessmentResponse response = new AssessmentResponse();
        response.setAssessmentId(assessment.getAssessmentId());
        response.setApplicationId(assessment.getApplication().getApplicationId());
        response.setStatus(assessment.getStatus());
        response.setValidationErrors(assessment.getValidationErrors());
        response.setIsAutomaticallyValidated(assessment.getIsAutomaticallyValidated());
        response.setCoordinatorComment(assessment.getCoordinatorComment());
        response.setCreatedAt(assessment.getCreatedAt());
        response.setReviewedAt(assessment.getReviewedAt());

        // --- YENİ EKLENEN VERİ BİRLEŞTİRME (JOIN) İŞLEMLERİ ---
        if (assessment.getApplication() != null) {
            // 1. Şirket ismini DTO'ya koyuyoruz
            response.setCompanyName(assessment.getApplication().getCompanyName());

            if (assessment.getApplication().getStudent() != null) {
                Student student = assessment.getApplication().getStudent();
                response.setStudentId(student.getUserId());
                response.setStudentNo(student.getStudentNo());
                response.setStudentName(student.getFirstName() + " " + student.getLastName());
            }
			// 4. Eğer supervisor/company evaluation varsa DTO'ya ekle
			if (assessment.getApplication().getCompanyEvaluation() != null) {
				var eval = assessment.getApplication().getCompanyEvaluation();
				response.setEngineerName(eval.getEngineerName());
				response.setEngineerProfession(eval.getEngineerProfession());
				response.setEngineerDepartment(eval.getEngineerDepartment());
				response.setSupervisorDepartment(eval.getSupervisorDepartment());
				response.setGrade(eval.getGrade());
				response.setAbsentDays(eval.getAbsentDays());
				response.setCompanyComment(eval.getCompanyComment());
				response.setDocumentStatus(eval.getDocumentStatus());
				response.setDraftSavedAt(eval.getDraftSavedAt());
			}
        }
        // ------------------------------------------------------

        return response;
    }

	/**
	 * Coordinator: Belirli bir assessment için supervisor tarafından doldurulan değerlendirme (draft veya kaydedilmiş) bilgisini al
	 * GET /api/assessments/{assessmentId}/supervisor-evaluation?coordinatorId={id}
	 */
	@GetMapping("/{assessmentId}/supervisor-evaluation")
	public ResponseEntity<?> getSupervisorEvaluation(
		@PathVariable Long assessmentId,
		@RequestParam Long coordinatorId
	) {
		try {
			Assessment assessment = assessmentService.getAssessmentById(assessmentId);
			Internship_Application application = assessment.getApplication();
			if (application == null) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Application not found for assessment"));
			}

			Company_Evaluation eval = application.getCompanyEvaluation();
			SupervisorDocumentDraftResponse response;
			if (eval == null) {
				Student student = application.getStudent();
				response = new SupervisorDocumentDraftResponse(
					application.getApplicationId(),
					student.getFirstName() + " " + student.getLastName(),
					student.getStudentNo(),
					student.getDepartment(),
					application.getCompanyName(),
					application.getSupervisorEmail(),
					null, null, null, null, null, null, null, "NOT_STARTED", null
				);
			} else {
				Student student = application.getStudent();
				response = new SupervisorDocumentDraftResponse(
					application.getApplicationId(),
					student.getFirstName() + " " + student.getLastName(),
					student.getStudentNo(),
					student.getDepartment(),
					application.getCompanyName(),
					application.getSupervisorEmail(),
					eval.getEngineerName(),
					eval.getEngineerProfession(),
					eval.getEngineerDepartment(),
					eval.getSupervisorDepartment(),
					eval.getGrade(),
					eval.getAbsentDays(),
					eval.getCompanyComment(),
					eval.getDocumentStatus(),
					eval.getDraftSavedAt()
				);
			}

			return ResponseEntity.ok(response);
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
		}
	}

	/**
	 * Coordinator: Supervisor tarafindan doldurulan degerlendirme formunu PDF olarak indir
	 * GET /api/assessments/{assessmentId}/supervisor-evaluation/pdf
	 */
	@GetMapping("/{assessmentId}/supervisor-evaluation/pdf")
	public ResponseEntity<?> downloadSupervisorEvaluationPdf(@PathVariable Long assessmentId) {
		try {
			SupervisorEvaluationPdf pdf = supervisorEvaluationPdfService.generateForAssessment(assessmentId);
			return ResponseEntity.ok()
				.contentType(MediaType.APPLICATION_PDF)
				.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + safeFileName(pdf.fileName()) + "\"")
				.body(pdf.content());
		} catch (NoSuchElementException exception) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", exception.getMessage()));
		}
	}

	private String safeFileName(String fileName) {
		if (fileName == null || fileName.isBlank()) {
			return "supervisor-report.pdf";
		}
		return fileName.replaceAll("[\\\\/\\r\\n\"]", "_");
	}
}
