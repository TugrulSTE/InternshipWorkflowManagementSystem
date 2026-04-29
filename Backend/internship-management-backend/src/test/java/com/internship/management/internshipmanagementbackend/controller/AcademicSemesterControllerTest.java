package com.internship.management.internshipmanagementbackend.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.internship.management.internshipmanagementbackend.dto.AcademicSemesterListResponse;
import com.internship.management.internshipmanagementbackend.dto.AcademicSemesterRequest;
import com.internship.management.internshipmanagementbackend.dto.AcademicSemesterResponse;
import com.internship.management.internshipmanagementbackend.service.AcademicSemesterService;

@ExtendWith(MockitoExtension.class)
class AcademicSemesterControllerTest {

    @Mock
    private AcademicSemesterService academicSemesterService;

    private AcademicSemesterController controller;

    @BeforeEach
    void setUp() {
        controller = new AcademicSemesterController(academicSemesterService);
    }

    @Test
    void createSemester() {
        AcademicSemesterRequest request = validRequest();
        AcademicSemesterResponse expected = response(1L, "2026-2027 Fall", true);

        when(academicSemesterService.createSemester(request)).thenReturn(expected);

        ResponseEntity<?> response = controller.createSemester(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(expected, response.getBody());
        verify(academicSemesterService, times(1)).createSemester(request);
    }

    @Test
    void createSemesterReturnsBadRequestWhenServiceThrowsIllegalArgumentException() {
        AcademicSemesterRequest request = validRequest();
        when(academicSemesterService.createSemester(request))
            .thenThrow(new IllegalArgumentException("term_name is required."));

        ResponseEntity<?> response = controller.createSemester(request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        assertEquals("term_name is required.", body.get("message"));
    }

    @Test
    void updateSemester() {
        Long semesterId = 10L;
        AcademicSemesterRequest request = validRequest();
        AcademicSemesterResponse expected = response(semesterId, "2026-2027 Fall", false);

        when(academicSemesterService.updateSemester(semesterId, request)).thenReturn(expected);

        ResponseEntity<?> response = controller.updateSemester(semesterId, request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(expected, response.getBody());
        verify(academicSemesterService, times(1)).updateSemester(semesterId, request);
    }

    @Test
    void updateSemesterReturnsNotFoundWhenSemesterDoesNotExist() {
        Long semesterId = 999L;
        AcademicSemesterRequest request = validRequest();
        when(academicSemesterService.updateSemester(semesterId, request))
            .thenThrow(new NoSuchElementException("Academic semester not found."));

        ResponseEntity<?> response = controller.updateSemester(semesterId, request);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        assertEquals("Academic semester not found.", body.get("message"));
    }

    @Test
    void listSemesters() {
        AcademicSemesterListResponse expected = new AcademicSemesterListResponse(
            1L,
            0,
            10,
            List.of(response(1L, "2026-2027 Fall", true))
        );

        when(academicSemesterService.listSemesters(0, 10)).thenReturn(expected);

        ResponseEntity<?> response = controller.listSemesters(0, 10);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(expected, response.getBody());
        verify(academicSemesterService, times(1)).listSemesters(0, 10);
    }

    @Test
    void getSemester() {
        Long semesterId = 1L;
        AcademicSemesterResponse expected = response(semesterId, "2026-2027 Fall", true);

        when(academicSemesterService.getSemester(semesterId)).thenReturn(expected);

        ResponseEntity<?> response = controller.getSemester(semesterId);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(expected, response.getBody());
        verify(academicSemesterService, times(1)).getSemester(semesterId);
    }

    @Test
    void getSemesterReturnsNotFoundWhenSemesterDoesNotExist() {
        when(academicSemesterService.getSemester(999L))
            .thenThrow(new NoSuchElementException("Academic semester not found."));

        ResponseEntity<?> response = controller.getSemester(999L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        assertEquals("Academic semester not found.", body.get("message"));
    }

    @Test
    void getCurrentActiveSemester() {
        AcademicSemesterResponse expected = response(2L, "2026-2027 Spring", true);
        when(academicSemesterService.getCurrentActiveSemester()).thenReturn(expected);

        ResponseEntity<?> response = controller.getCurrentActiveSemester();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(expected, response.getBody());
        verify(academicSemesterService, times(1)).getCurrentActiveSemester();
    }

    @Test
    void getCurrentActiveSemesterReturnsNotFoundWhenNoneExists() {
        when(academicSemesterService.getCurrentActiveSemester())
            .thenThrow(new NoSuchElementException("No active semester found for today."));

        ResponseEntity<?> response = controller.getCurrentActiveSemester();

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        assertEquals("No active semester found for today.", body.get("message"));
    }

    @Test
    void activateSemester() {
        Long semesterId = 7L;
        AcademicSemesterResponse expected = response(semesterId, "2026-2027 Fall", true);
        when(academicSemesterService.activateSemester(semesterId)).thenReturn(expected);

        ResponseEntity<?> response = controller.activateSemester(semesterId);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(expected, response.getBody());
        verify(academicSemesterService, times(1)).activateSemester(semesterId);
    }

    @Test
    void deactivateSemester() {
        Long semesterId = 7L;
        AcademicSemesterResponse expected = response(semesterId, "2026-2027 Fall", false);
        when(academicSemesterService.deactivateSemester(semesterId)).thenReturn(expected);

        ResponseEntity<?> response = controller.deactivateSemester(semesterId);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(expected, response.getBody());
        verify(academicSemesterService, times(1)).deactivateSemester(semesterId);
    }

    @Test
    void deleteSemester() {
        Long semesterId = 22L;
        doNothing().when(academicSemesterService).deleteSemester(semesterId);

        ResponseEntity<?> response = controller.deleteSemester(semesterId);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        assertEquals("Academic semester deleted successfully.", body.get("message"));
        verify(academicSemesterService, times(1)).deleteSemester(semesterId);
    }

    @Test
    void deleteSemesterReturnsNotFoundWhenSemesterDoesNotExist() {
        Long semesterId = 123L;
        doThrow(new NoSuchElementException("Academic semester not found."))
            .when(academicSemesterService)
            .deleteSemester(semesterId);

        ResponseEntity<?> response = controller.deleteSemester(semesterId);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        assertTrue(body.containsKey("message"));
        assertEquals("Academic semester not found.", body.get("message"));
    }

    private AcademicSemesterRequest validRequest() {
        AcademicSemesterRequest request = new AcademicSemesterRequest();
        request.setTerm_name("2026-2027 Fall");
        request.setStart_date(LocalDate.of(2026, 9, 1));
        request.setEnd_date(LocalDate.of(2026, 12, 15));
        request.setDeadline(LocalDate.of(2026, 12, 20));
        request.setActive(true);
        return request;
    }

    private AcademicSemesterResponse response(Long id, String termName, Boolean active) {
        return new AcademicSemesterResponse(
            id,
            termName,
            LocalDate.of(2026, 9, 1),
            LocalDate.of(2026, 12, 15),
            LocalDate.of(2026, 12, 20),
            active
        );
    }
}