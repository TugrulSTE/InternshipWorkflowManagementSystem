package com.internship.management.internshipmanagementbackend.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.Authentication;

import com.internship.management.internshipmanagementbackend.dto.ApplicationMutationResponse;
import com.internship.management.internshipmanagementbackend.dto.ApplicationRequest;
import com.internship.management.internshipmanagementbackend.service.ApplicationService;
import com.internship.management.internshipmanagementbackend.service.AssessmentService;

@ExtendWith(MockitoExtension.class)
class AdminApplicationControllerTest {

    @Mock
    private ApplicationService applicationService;

    @Mock
    private AssessmentService assessmentService;

    @Mock
    private Authentication authentication;

    private AdminApplicationController controller;

    @BeforeEach
    void setUp() {
        controller = new AdminApplicationController(applicationService, assessmentService);
    }

    @Test
    void createApplicationAsAdminReturnsUnauthorizedWhenAuthenticationMissing() {
        ApplicationRequest request = validRequest();

        ResponseEntity<?> response = controller.createApplicationAsAdmin(request, null);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        assertEquals("Authentication is required.", body.get("message"));
    }

    @Test
    void createApplicationAsAdminCreatesAssessmentAndReturnsCreatedResponse() {
        ApplicationRequest request = validRequest();
        ApplicationMutationResponse mutationResponse = new ApplicationMutationResponse(11L, "Pending Review", "Application created successfully.");
        when(authentication.isAuthenticated()).thenReturn(true);
        when(applicationService.createApplication(request)).thenReturn(mutationResponse);

        ResponseEntity<?> response = controller.createApplicationAsAdmin(request, authentication);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(mutationResponse, response.getBody());
        verify(applicationService, times(1)).createApplication(request);
        verify(assessmentService, times(1)).createAndValidateAssessment(11L);
    }

    @Test
    void createApplicationAsAdminReturnsBadRequestWhenValidationFails() {
        ApplicationRequest request = validRequest();
        when(authentication.isAuthenticated()).thenReturn(true);
        when(applicationService.createApplication(request)).thenThrow(new IllegalArgumentException("company_name is required."));

        ResponseEntity<?> response = controller.createApplicationAsAdmin(request, authentication);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        assertEquals("company_name is required.", body.get("message"));
        verify(assessmentService, times(0)).createAndValidateAssessment(org.mockito.ArgumentMatchers.anyLong());
    }

    @Test
    void createApplicationAsAdminReturnsInternalServerErrorWhenPdfProcessingFails() {
        ApplicationRequest request = validRequest();
        when(authentication.isAuthenticated()).thenReturn(true);
        when(applicationService.createApplication(request)).thenThrow(new IllegalStateException("PDF failed"));

        ResponseEntity<?> response = controller.createApplicationAsAdmin(request, authentication);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        assertEquals("Failed to process the application PDF.", body.get("message"));
    }

    private ApplicationRequest validRequest() {
        ApplicationRequest request = new ApplicationRequest();
        request.setUser_id(1L);
        request.setSemester_id(1L);
        request.setCompany_name("Acme");
        request.setCompany_tax_id("1234567890");
        request.setSupervisor_email("mentor@acme.com");
        request.setStart_date(LocalDate.of(2026, 6, 1));
        request.setEnd_date(LocalDate.of(2026, 7, 1));
        request.setReport_pdf(new MockMultipartFile("report_pdf", "report.pdf", MediaType.APPLICATION_PDF_VALUE, new byte[] {1}));
        return request;
    }
}


