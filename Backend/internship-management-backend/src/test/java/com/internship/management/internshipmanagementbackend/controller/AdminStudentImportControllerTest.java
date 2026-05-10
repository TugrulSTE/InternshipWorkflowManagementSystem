package com.internship.management.internshipmanagementbackend.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.Authentication;

import com.internship.management.internshipmanagementbackend.dto.StudentImportResponse;
import com.internship.management.internshipmanagementbackend.dto.StudentImportRowError;
import com.internship.management.internshipmanagementbackend.service.AdminStudentImportService;

@ExtendWith(MockitoExtension.class)
class AdminStudentImportControllerTest {

    @Mock
    private AdminStudentImportService importService;

    @Mock
    private Authentication authentication;

    private AdminStudentImportController controller;

    @BeforeEach
    void setUp() {
        controller = new AdminStudentImportController(importService);
    }

    @Test
    void importStudentsReturnsUnauthorizedWhenAuthenticationMissing() {
        MockMultipartFile file = new MockMultipartFile("file", "students.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", new byte[] {1});

        ResponseEntity<?> response = controller.importStudents(file, null);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        java.util.Map<?, ?> body = assertInstanceOf(java.util.Map.class, response.getBody());
        assertEquals("Authentication is required.", body.get("message"));
    }

    @Test
    void importStudentsDelegatesToServiceWhenAuthenticated() {
        MockMultipartFile file = new MockMultipartFile("file", "students.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", new byte[] {1});
        StudentImportResponse expected = new StudentImportResponse(1, 1, 0, 0, List.of(new StudentImportRowError(2, "email is required")));
        when(authentication.isAuthenticated()).thenReturn(true);
        when(importService.importStudents(file)).thenReturn(expected);

        ResponseEntity<?> response = controller.importStudents(file, authentication);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(expected, response.getBody());
        verify(importService, times(1)).importStudents(file);
    }
}


