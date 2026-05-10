package com.internship.management.internshipmanagementbackend.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.internship.management.internshipmanagementbackend.dto.ApplicationMutationResponse;
import com.internship.management.internshipmanagementbackend.dto.ApplicationRequest;
import com.internship.management.internshipmanagementbackend.security.AuthenticatedUser;
import com.internship.management.internshipmanagementbackend.service.ApplicationService;
import com.internship.management.internshipmanagementbackend.service.AssessmentService;

@RestController
@RequestMapping("/api/admin/applications")
@CrossOrigin(origins = "http://localhost:4200")
public class AdminApplicationController {

    private final ApplicationService applicationService;
    private final AssessmentService assessmentService;

    public AdminApplicationController(ApplicationService applicationService, AssessmentService assessmentService) {
        this.applicationService = applicationService;
        this.assessmentService = assessmentService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> createApplicationAsAdmin(@ModelAttribute ApplicationRequest request, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401).body(Map.of("message", "Authentication is required."));
        }

        try {
            ApplicationMutationResponse response = applicationService.createApplication(request);
            // create assessment automatically
            assessmentService.createAndValidateAssessment(response.application_id());
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
        } catch (IllegalStateException exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("message", "Failed to process the application PDF."));
        }
    }
}




