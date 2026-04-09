package com.internship.management.internshipmanagementbackend.controller;

import java.util.Map;
import java.util.NoSuchElementException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.internship.management.internshipmanagementbackend.dto.AcademicSemesterListResponse;
import com.internship.management.internshipmanagementbackend.dto.AcademicSemesterRequest;
import com.internship.management.internshipmanagementbackend.dto.AcademicSemesterResponse;
import com.internship.management.internshipmanagementbackend.service.AcademicSemesterService;

@RestController
@RequestMapping("/api/academic-semesters")
@CrossOrigin(origins = "http://localhost:4200")
public class AcademicSemesterController {

    private final AcademicSemesterService academicSemesterService;

    public AcademicSemesterController(AcademicSemesterService academicSemesterService) {
        this.academicSemesterService = academicSemesterService;
    }

    @PostMapping
    public ResponseEntity<?> createSemester(@RequestBody AcademicSemesterRequest request) {
        try {
            AcademicSemesterResponse response = academicSemesterService.createSemester(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
        }
    }

    @PutMapping("/{semesterId}")
    public ResponseEntity<?> updateSemester(
        @PathVariable Long semesterId,
        @RequestBody AcademicSemesterRequest request
    ) {
        try {
            AcademicSemesterResponse response = academicSemesterService.updateSemester(semesterId, request);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
        } catch (NoSuchElementException exception) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", exception.getMessage()));
        }
    }

    @GetMapping
    public ResponseEntity<?> listSemesters(
        @RequestParam(value = "page", defaultValue = "0") int page,
        @RequestParam(value = "size", defaultValue = "10") int size
    ) {
        AcademicSemesterListResponse response = academicSemesterService.listSemesters(page, size);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{semesterId}")
    public ResponseEntity<?> getSemester(@PathVariable Long semesterId) {
        try {
            AcademicSemesterResponse response = academicSemesterService.getSemester(semesterId);
            return ResponseEntity.ok(response);
        } catch (NoSuchElementException exception) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", exception.getMessage()));
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
        }
    }

    @GetMapping("/current/active")
    public ResponseEntity<?> getCurrentActiveSemester() {
        try {
            AcademicSemesterResponse response = academicSemesterService.getCurrentActiveSemester();
            return ResponseEntity.ok(response);
        } catch (NoSuchElementException exception) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", exception.getMessage()));
        }
    }

    @PutMapping("/{semesterId}/activate")
    public ResponseEntity<?> activateSemester(@PathVariable Long semesterId) {
        try {
            AcademicSemesterResponse response = academicSemesterService.activateSemester(semesterId);
            return ResponseEntity.ok(response);
        } catch (NoSuchElementException exception) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", exception.getMessage()));
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
        }
    }

    @PutMapping("/{semesterId}/deactivate")
    public ResponseEntity<?> deactivateSemester(@PathVariable Long semesterId) {
        try {
            AcademicSemesterResponse response = academicSemesterService.deactivateSemester(semesterId);
            return ResponseEntity.ok(response);
        } catch (NoSuchElementException exception) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", exception.getMessage()));
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
        }
    }

    @DeleteMapping("/{semesterId}")
    public ResponseEntity<?> deleteSemester(@PathVariable Long semesterId) {
        try {
            academicSemesterService.deleteSemester(semesterId);
            return ResponseEntity.ok(Map.of("message", "Academic semester deleted successfully."));
        } catch (NoSuchElementException exception) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", exception.getMessage()));
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
        }
    }
}
