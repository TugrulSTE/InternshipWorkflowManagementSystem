package com.internship.management.internshipmanagementbackend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.internship.management.internshipmanagementbackend.dto.StudentImportResponse;
import com.internship.management.internshipmanagementbackend.security.AuthenticatedUser;
import com.internship.management.internshipmanagementbackend.service.AdminStudentImportService;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "http://localhost:4200")
public class AdminStudentImportController {

    private final AdminStudentImportService importService;

    public AdminStudentImportController(AdminStudentImportService importService) {
        this.importService = importService;
    }

    @PostMapping(path = "/students/import", consumes = "multipart/form-data")
    public ResponseEntity<?> importStudents(@RequestParam("file") MultipartFile file, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401).body(java.util.Map.of("message", "Authentication is required."));
        }

        // SecurityConfig already ensures only ADMIN role can hit this endpoint
        StudentImportResponse response = importService.importStudents(file);
        return ResponseEntity.ok(response);
    }
}



