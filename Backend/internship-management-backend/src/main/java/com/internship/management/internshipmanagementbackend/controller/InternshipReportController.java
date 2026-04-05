package com.internship.management.internshipmanagementbackend.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.internship.management.internshipmanagementbackend.model.InternshipReportSubmission;
import com.internship.management.internshipmanagementbackend.service.InternshipReportSubmissionService;

@RestController
@RequestMapping("/api/internship-reports")
@CrossOrigin(origins = "http://localhost:4200")
public class InternshipReportController {

    private final InternshipReportSubmissionService submissionService;

    public InternshipReportController(InternshipReportSubmissionService submissionService) {
        this.submissionService = submissionService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> createSubmission(
        @RequestParam(required = false) String studentName,
        @RequestParam(required = false) String studentClass,
        @RequestParam(required = false) String studentNumber,
        @RequestParam(required = false) String companyName,
        @RequestParam(required = false) String companyAddress,
        @RequestParam(required = false) String reportDetails,
        @RequestParam(required = false) MultipartFile reportPdf
    ) {
        try {
            InternshipReportSubmission submission = submissionService.createSubmission(
                studentName,
                studentClass,
                studentNumber,
                companyName,
                companyAddress,
                reportDetails,
                reportPdf
            );

            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", submission.getId(),
                "status", submission.getStatus(),
                "message", "Internship report submitted successfully."
            ));
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
        } catch (IllegalStateException exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("message", "Failed to store the internship report."));
        }
    }
}
