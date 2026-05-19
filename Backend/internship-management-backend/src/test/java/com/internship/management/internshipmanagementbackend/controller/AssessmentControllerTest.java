package com.internship.management.internshipmanagementbackend.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import com.internship.management.internshipmanagementbackend.model.Company_Evaluation;
import com.internship.management.internshipmanagementbackend.dto.SupervisorDocumentDraftResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.internship.management.internshipmanagementbackend.dto.AssessmentDecisionRequest;
import com.internship.management.internshipmanagementbackend.dto.AssessmentResponse;
import com.internship.management.internshipmanagementbackend.model.Assessment;
import com.internship.management.internshipmanagementbackend.model.Internship_Application;
import com.internship.management.internshipmanagementbackend.model.Student;
import com.internship.management.internshipmanagementbackend.service.AssessmentService;
import com.internship.management.internshipmanagementbackend.service.AssessmentService.AssessmentApprovalResult;
import com.internship.management.internshipmanagementbackend.service.SupervisorTokenService;

@ExtendWith(MockitoExtension.class)
class AssessmentControllerTest {

    @Mock
    private AssessmentService assessmentService;

    private AssessmentController controller;

    @BeforeEach
    void setUp() {
        controller = new AssessmentController(assessmentService);
    }

    @Test
    void createAndValidateAssessmentReturnsApprovedResponse() {
        Assessment assessment = assessment(1L, true, "APPROVED");
        assessment.setValidationErrors(List.of());
        when(assessmentService.createAndValidateAssessment(11L)).thenReturn(assessment);

        ResponseEntity<?> response = controller.createAndValidateAssessment(11L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        assertEquals("APPROVED", body.get("status"));
        AssessmentResponse dto = (AssessmentResponse) body.get("assessment");
        assertEquals(1L, dto.getAssessmentId());
        assertEquals("Acme", dto.getCompanyName());
    }

    @Test
    void createAndValidateAssessmentReturnsValidationFailedResponse() {
        Assessment assessment = assessment(2L, false, "PENDING_REVIEW");
        assessment.setValidationErrors(List.of("Staj süresi..."));
        when(assessmentService.createAndValidateAssessment(12L)).thenReturn(assessment);

        ResponseEntity<?> response = controller.createAndValidateAssessment(12L);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        assertEquals("VALIDATION_FAILED", body.get("status"));
        assertEquals(1, ((List<?>) body.get("errors")).size());
    }

    @Test
    void createAndValidateAssessmentReturnsBadRequestWhenServiceThrows() {
        when(assessmentService.createAndValidateAssessment(99L)).thenThrow(new RuntimeException("Başvuru bulunamadı"));

        ResponseEntity<?> response = controller.createAndValidateAssessment(99L);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        assertEquals("Başvuru bulunamadı", body.get("message"));
    }

    @Test
    void getPendingAssessmentsForReviewReturnsList() {
        Assessment assessment = assessment(3L, false, "PENDING_REVIEW");
        when(assessmentService.getPendingAssessmentsForReview()).thenReturn(List.of(assessment));

        ResponseEntity<?> response = controller.getPendingAssessmentsForReview();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        assertEquals(1, body.get("total"));
        assertEquals(1, ((List<?>) body.get("assessments")).size());
    }

    @Test
    void approveAssessmentReturnsOkAndDelegates() {
        Assessment assessment = assessment(4L, true, "APPROVED");
        SupervisorTokenService.IssuedSupervisorToken token = new SupervisorTokenService.IssuedSupervisorToken(
            "raw-token",
            "http://localhost:4200/supervisor/verify-token?token=raw-token",
            Instant.parse("2030-01-01T00:00:00Z"),
            "123456"
        );
        when(assessmentService.approveAssessment(4L, "Looks good", 9L))
            .thenReturn(new AssessmentApprovalResult(assessment, token));
        AssessmentDecisionRequest request = new AssessmentDecisionRequest();
        request.setCoordinatorComment("Looks good");

        ResponseEntity<?> response = controller.approveAssessment(4L, request, 9L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        assertEquals("Başvuru başarıyla onaylanmıştır. Öğrenciye bildirim gönderilmiştir.", body.get("message"));
        assertEquals("http://localhost:4200/supervisor/verify-token?token=raw-token", body.get("supervisor_link"));
        assertEquals("123456", body.get("dev_verification_code"));
        verify(assessmentService, times(1)).approveAssessment(4L, "Looks good", 9L);
    }

    @Test
    void rejectAssessmentReturnsOkAndDelegates() {
        Assessment assessment = assessment(5L, true, "REJECTED");
        when(assessmentService.rejectAssessment(5L, "Revise it", 8L)).thenReturn(assessment);
        AssessmentDecisionRequest request = new AssessmentDecisionRequest();
        request.setCoordinatorComment("Revise it");

        ResponseEntity<?> response = controller.rejectAssessment(5L, request, 8L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        assertEquals("Başvuru reddedilmiştir. Öğrenciye bildirim gönderilmiştir.", body.get("message"));
        verify(assessmentService, times(1)).rejectAssessment(5L, "Revise it", 8L);
    }

    @Test
    void getStudentAssessmentsReturnsList() {
        Assessment assessment = assessment(6L, true, "APPROVED");
        when(assessmentService.getStudentAssessments(77L)).thenReturn(List.of(assessment));

        ResponseEntity<?> response = controller.getStudentAssessments(77L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        List<?> body = assertInstanceOf(List.class, response.getBody());
        assertEquals(1, body.size());
        verify(assessmentService, times(1)).getStudentAssessments(77L);
    }

    @Test
    void mapToResponseIncludesCompanyEvaluation() {
        Assessment assessment = assessment(10L, false, "PENDING_REVIEW");
        Company_Evaluation eval = new Company_Evaluation();
        eval.setEngineerName("Company Eng");
        eval.setEngineerProfession("Software Eng");
        eval.setEngineerDepartment("Platform");
        eval.setSupervisorDepartment("Engineering");
        eval.setGrade(92);
        eval.setAbsentDays(0);
        eval.setCompanyComment("Well done");
        eval.setDocumentStatus("DRAFT");
        eval.setDraftSavedAt(Instant.now());
        assessment.getApplication().setCompanyEvaluation(eval);

        when(assessmentService.getPendingAssessmentsForReview()).thenReturn(List.of(assessment));

        ResponseEntity<?> response = controller.getPendingAssessmentsForReview();
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        List<?> assessments = (List<?>) body.get("assessments");
        AssessmentResponse dto = (AssessmentResponse) assessments.get(0);

        assertEquals("Company Eng", dto.getEngineerName());
        assertEquals(92, dto.getGrade());
        assertEquals("DRAFT", dto.getDocumentStatus());
    }

    @Test
    void getSupervisorEvaluationEndpointReturnsDraftResponse() {
        Assessment assessment = assessment(20L, true, "APPROVED");
        Company_Evaluation eval = new Company_Evaluation();
        eval.setEngineerName("Eng X");
        eval.setEngineerProfession("Prof X");
        eval.setEngineerDepartment("Dept X");
        eval.setSupervisorDepartment("SupDept");
        eval.setGrade(75);
        eval.setAbsentDays(3);
        eval.setCompanyComment("OK");
        eval.setDocumentStatus("DRAFT");
        eval.setDraftSavedAt(Instant.now());
        assessment.getApplication().setCompanyEvaluation(eval);

        when(assessmentService.getAssessmentById(20L)).thenReturn(assessment);

        ResponseEntity<?> response = controller.getSupervisorEvaluation(20L, 1L);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        SupervisorDocumentDraftResponse resp = assertInstanceOf(SupervisorDocumentDraftResponse.class, response.getBody());
        assertEquals("Eng X", resp.engineer_name());
        assertEquals(75, resp.grade());
        assertEquals("DRAFT", resp.document_status());
    }

    private Assessment assessment(Long assessmentId, boolean automaticallyValidated, String status) {
        Student student = new Student();
        student.setUserId(77L);
        student.setEmail("student@example.com");

        Internship_Application application = new Internship_Application();
        application.setApplicationId(11L);
        application.setCompanyName("Acme");
        application.setStudent(student);

        Assessment assessment = new Assessment();
        assessment.setAssessmentId(assessmentId);
        assessment.setApplication(application);
        assessment.setStatus(status);
        assessment.setIsAutomaticallyValidated(automaticallyValidated);
        assessment.setValidationErrors(List.of());
        assessment.setCreatedAt(LocalDateTime.now());
        return assessment;
    }
}

