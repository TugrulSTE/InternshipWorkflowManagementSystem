package com.internship.management.internshipmanagementbackend.controller;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;

import com.internship.management.internshipmanagementbackend.dto.ApplicationDetailResponse;
import com.internship.management.internshipmanagementbackend.dto.ApplicationMutationResponse;
import com.internship.management.internshipmanagementbackend.dto.ApplicationPdfResponse;
import com.internship.management.internshipmanagementbackend.dto.ApplicationRequest;
import com.internship.management.internshipmanagementbackend.dto.ApplicationSummaryResponse;
import com.internship.management.internshipmanagementbackend.model.Internship_Application;
import com.internship.management.internshipmanagementbackend.service.ApplicationService;
import com.internship.management.internshipmanagementbackend.service.AssessmentService;
import com.internship.management.internshipmanagementbackend.service.SupervisorTokenService;

@ExtendWith(MockitoExtension.class)
class ApplicationControllerTest {

    @Mock
    private ApplicationService applicationService;

    @Mock
    private AssessmentService assessmentService;

    @Mock
    private SupervisorTokenService supervisorTokenService;

    private ApplicationController controller;

    @BeforeEach
    void setUp() {
        controller = new ApplicationController(applicationService, assessmentService, supervisorTokenService);
    }

    @Test
    void createApplicationReturnsCreatedAndTriggersAssessment() {
        ApplicationRequest request = request();
        ApplicationMutationResponse responseBody = new ApplicationMutationResponse(1L, "Pending Review", "Application created successfully.");
        Internship_Application application = new Internship_Application();
        when(applicationService.createApplication(request)).thenReturn(responseBody);
        when(applicationService.getApplicationEntity(1L)).thenReturn(application);

        ResponseEntity<?> response = controller.createApplication(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(responseBody, response.getBody());
        verify(applicationService, times(1)).createApplication(request);
        verify(supervisorTokenService, times(1)).issueToken(application);
        verify(assessmentService, times(1)).createAndValidateAssessment(1L);
    }

    @Test
    void createApplicationReturnsBadRequestWhenValidationFails() {
        ApplicationRequest request = request();
        when(applicationService.createApplication(request)).thenThrow(new IllegalArgumentException("company_name is required."));

        ResponseEntity<?> response = controller.createApplication(request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        assertEquals("company_name is required.", body.get("message"));
    }

    @Test
    void updateApplicationReturnsOk() {
        ApplicationRequest request = request();
        ApplicationMutationResponse responseBody = new ApplicationMutationResponse(2L, "Pending Review", "Application updated successfully.");
        when(applicationService.updateApplication(2L, request)).thenReturn(responseBody);

        ResponseEntity<?> response = controller.updateApplication(2L, request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(responseBody, response.getBody());
    }

    @Test
    void updateApplicationReturnsNotFoundWhenMissing() {
        ApplicationRequest request = request();
        when(applicationService.updateApplication(404L, request)).thenThrow(new java.util.NoSuchElementException("Application not found."));

        ResponseEntity<?> response = controller.updateApplication(404L, request);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        assertEquals("Application not found.", body.get("message"));
    }

    @Test
    void listApplicationsReturnsList() {
        when(applicationService.listApplications(7L, null)).thenReturn(List.of(summary(1L), summary(2L)));

        ResponseEntity<?> response = controller.listApplications(7L, null);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        List<?> body = assertInstanceOf(List.class, response.getBody());
        assertEquals(2, body.size());
        verify(applicationService, times(1)).listApplications(7L, null);
    }

    @Test
    void listApplicationsReturnsBadRequestWhenBothFiltersMissingOrInvalid() {
        when(applicationService.listApplications(null, null)).thenThrow(new IllegalArgumentException("Either user_id or semester_id is required."));

        ResponseEntity<?> response = controller.listApplications(null, null);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        assertEquals("Either user_id or semester_id is required.", body.get("message"));
    }

    @Test
    void getApplicationReturnsDetail() {
        ApplicationDetailResponse detail = new ApplicationDetailResponse(1L, 7L, 9L, "Acme", "1234567890", "mentor@acme.com", LocalDate.of(2026, 6, 1), LocalDate.of(2026, 8, 31), "Pending Review");
        when(applicationService.getApplication(1L)).thenReturn(detail);

        ResponseEntity<?> response = controller.getApplication(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(detail, response.getBody());
    }

    @Test
    void getApplicationReturnsNotFoundWhenMissing() {
        when(applicationService.getApplication(404L)).thenThrow(new java.util.NoSuchElementException("Application not found."));

        ResponseEntity<?> response = controller.getApplication(404L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        assertEquals("Application not found.", body.get("message"));
    }

    @Test
    void downloadApplicationPdfReturnsBinaryResponse() {
        ApplicationPdfResponse pdf = new ApplicationPdfResponse("pdf-bytes".getBytes(), "student/report.pdf", MediaType.APPLICATION_PDF_VALUE);
        when(applicationService.getApplicationPdf(1L)).thenReturn(pdf);

        ResponseEntity<?> response = controller.downloadApplicationPdf(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(MediaType.APPLICATION_PDF, response.getHeaders().getContentType());
        assertEquals("attachment; filename=\"student_report.pdf\"", response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION));
        assertArrayEquals("pdf-bytes".getBytes(), (byte[]) response.getBody());
    }

    @Test
    void downloadApplicationPdfReturnsNotFoundWhenMissing() {
        when(applicationService.getApplicationPdf(404L)).thenThrow(new java.util.NoSuchElementException("Application not found."));

        ResponseEntity<?> response = controller.downloadApplicationPdf(404L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        assertEquals("Application not found.", body.get("message"));
    }

    private ApplicationRequest request() {
        ApplicationRequest request = new ApplicationRequest();
        request.setUser_id(7L);
        request.setSemester_id(9L);
        request.setCompany_name("Acme");
        request.setCompany_tax_id("1234567890");
        request.setSupervisor_email("mentor@acme.com");
        request.setStart_date(LocalDate.of(2026, 6, 1));
        request.setEnd_date(LocalDate.of(2026, 8, 31));
        request.setAttendance_percentage(95.0);
        request.setReport_pdf(new MockMultipartFile("report_pdf", "report.pdf", MediaType.APPLICATION_PDF_VALUE, "pdf-bytes".getBytes()));
        return request;
    }

    private ApplicationSummaryResponse summary(Long id) {
        return new ApplicationSummaryResponse(id, "Company " + id, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 8, 31), "Pending Review");
    }
}


