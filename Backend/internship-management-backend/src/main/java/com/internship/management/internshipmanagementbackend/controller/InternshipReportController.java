package com.internship.management.internshipmanagementbackend.controller;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.internship.management.internshipmanagementbackend.dto.ApplicationDetailResponse;
import com.internship.management.internshipmanagementbackend.dto.ApplicationMutationResponse;
import com.internship.management.internshipmanagementbackend.dto.ApplicationRequest;
import com.internship.management.internshipmanagementbackend.dto.ApplicationSummaryResponse;
import com.internship.management.internshipmanagementbackend.service.ApplicationService;
import com.internship.management.internshipmanagementbackend.service.AssessmentService;
import com.internship.management.internshipmanagementbackend.service.SupervisorTokenService;

@RestController
@RequestMapping("/api/internship-reports")
@CrossOrigin(origins = "http://localhost:4200")
public class InternshipReportController {

    private final ApplicationService applicationService;
    private final AssessmentService assessmentService;
    private final SupervisorTokenService supervisorTokenService;

    public InternshipReportController(
        ApplicationService applicationService,
        AssessmentService assessmentService,
        SupervisorTokenService supervisorTokenService
    ) {
        this.applicationService = applicationService;
        this.assessmentService = assessmentService;
        this.supervisorTokenService = supervisorTokenService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> submitInternshipReport(@ModelAttribute ApplicationRequest request) {
        try {
            ApplicationMutationResponse response = applicationService.createApplication(request);
            supervisorTokenService.issueToken(applicationService.getApplicationEntity(response.application_id()));
            // Otomatik Assessment oluştur ve doğrula
            assessmentService.createAndValidateAssessment(response.application_id());
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
        } catch (IllegalStateException exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("message", "Failed to process the internship report PDF."));
        }
    }

    @PutMapping(value = "/{reportId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> updateInternshipReport(
        @PathVariable Long reportId,
        @ModelAttribute ApplicationRequest request
    ) {
        try {
            ApplicationMutationResponse response = applicationService.updateApplication(reportId, request);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
        } catch (NoSuchElementException exception) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", exception.getMessage()));
        } catch (IllegalStateException exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("message", "Failed to process the internship report PDF."));
        }
    }

    @GetMapping
    public ResponseEntity<?> listInternshipReports(@RequestParam("user_id") Long userId) {
        try {
            List<ApplicationSummaryResponse> responses = applicationService.listApplications(userId);
            return ResponseEntity.ok(responses);
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
        }
    }

    @GetMapping("/{reportId}")
    public ResponseEntity<?> getInternshipReport(@PathVariable Long reportId) {
        try {
            ApplicationDetailResponse response = applicationService.getApplication(reportId);
            return ResponseEntity.ok(response);
        } catch (NoSuchElementException exception) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", exception.getMessage()));
        }
    }
}
