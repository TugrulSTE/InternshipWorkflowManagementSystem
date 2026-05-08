package com.internship.management.internshipmanagementbackend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import com.internship.management.internshipmanagementbackend.dto.AcademicSemesterListResponse;
import com.internship.management.internshipmanagementbackend.dto.AcademicSemesterRequest;
import com.internship.management.internshipmanagementbackend.dto.AcademicSemesterResponse;
import com.internship.management.internshipmanagementbackend.dto.SystemRuleResponse;
import com.internship.management.internshipmanagementbackend.model.Academic_Semester;
import com.internship.management.internshipmanagementbackend.repository.AcademicSemesterRepository;

@ExtendWith(MockitoExtension.class)
class AcademicSemesterServiceTest {

    @Mock
    private AcademicSemesterRepository academicSemesterRepository;

    @Mock
    private SystemRuleService systemRuleService;

    @InjectMocks
    private AcademicSemesterService academicSemesterService;

    @BeforeEach
    void setUp() {
        lenient().when(systemRuleService.getRules()).thenReturn(new SystemRuleResponse(20, false, false, 80.0));
    }

    @Test
    void createSemester() {
        AcademicSemesterRequest request = request(" 2026-2027 Fall ", true);

        when(academicSemesterRepository.existsByTermName("2026-2027 Fall")).thenReturn(false);
        when(academicSemesterRepository.existsByStartDateLessThanEqualAndEndDateGreaterThanEqual(
            request.getEnd_date(), request.getStart_date()
        )).thenReturn(false);
        when(academicSemesterRepository.save(any(Academic_Semester.class))).thenAnswer(invocation -> {
            Academic_Semester saved = invocation.getArgument(0);
            if (saved.getSemesterId() == null) {
                saved.setSemesterId(10L);
            }
            return saved;
        });

        Academic_Semester currentlyActive = semester(5L, "2025-2026 Spring", true);
        currentlyActive.setStartDate(LocalDate.of(2026, 2, 1));
        when(academicSemesterRepository.findByActiveOrderByStartDateDesc(true))
            .thenReturn(List.of(semester(10L, "2026-2027 Fall", true), currentlyActive));

        AcademicSemesterResponse response = academicSemesterService.createSemester(request);

        assertEquals(10L, response.semester_id());
        assertEquals("2026-2027 Fall", response.term_name());
        assertTrue(response.active());

        ArgumentCaptor<Academic_Semester> saveCaptor = ArgumentCaptor.forClass(Academic_Semester.class);
        verify(academicSemesterRepository, times(2)).save(saveCaptor.capture());
        List<Academic_Semester> savedEntities = saveCaptor.getAllValues();
        assertEquals("2026-2027 Fall", savedEntities.get(0).getTermName());
        assertFalse(savedEntities.get(1).isActive());
        assertEquals(5L, savedEntities.get(1).getSemesterId());
    }

    @Test
    void createSemesterRejectsDuplicateTermName() {
        AcademicSemesterRequest request = request("2026-2027 Fall", true);
        when(academicSemesterRepository.existsByTermName("2026-2027 Fall")).thenReturn(true);

        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> academicSemesterService.createSemester(request)
        );

        assertEquals("term_name already exists.", exception.getMessage());
        verify(academicSemesterRepository, never()).save(any());
    }

    @Test
    void updateSemester() {
        Long semesterId = 11L;
        AcademicSemesterRequest request = request("2026-2027 Spring", true);
        Academic_Semester existing = semester(semesterId, "2025-2026 Fall", false);

        when(academicSemesterRepository.findById(semesterId)).thenReturn(Optional.of(existing));
        when(academicSemesterRepository.existsByTermName("2026-2027 Spring")).thenReturn(false);
        when(academicSemesterRepository.existsBySemesterIdNotAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            semesterId,
            request.getEnd_date(),
            request.getStart_date()
        )).thenReturn(false);
        when(academicSemesterRepository.save(any(Academic_Semester.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(academicSemesterRepository.findByActiveOrderByStartDateDesc(true))
            .thenReturn(List.of(semester(semesterId, "2026-2027 Spring", true), semester(99L, "Old Active", true)));

        AcademicSemesterResponse response = academicSemesterService.updateSemester(semesterId, request);

        assertEquals(semesterId, response.semester_id());
        assertEquals("2026-2027 Spring", response.term_name());
        assertTrue(response.active());
        verify(academicSemesterRepository, times(2)).save(any(Academic_Semester.class));
    }

    @Test
    void updateSemesterRejectsNullId() {
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> academicSemesterService.updateSemester(null, request("2026-2027 Spring", false))
        );

        assertEquals("semester_id is required.", exception.getMessage());
        verify(academicSemesterRepository, never()).save(any());
    }

    @Test
    void getSemester() {
        Academic_Semester existing = semester(3L, "2026-2027 Fall", true);
        when(academicSemesterRepository.findById(3L)).thenReturn(Optional.of(existing));

        AcademicSemesterResponse response = academicSemesterService.getSemester(3L);

        assertEquals(3L, response.semester_id());
        assertEquals("2026-2027 Fall", response.term_name());
        assertTrue(response.active());
    }

    @Test
    void getSemesterThrowsWhenNotFound() {
        when(academicSemesterRepository.findById(404L)).thenReturn(Optional.empty());

        NoSuchElementException exception = assertThrows(
            NoSuchElementException.class,
            () -> academicSemesterService.getSemester(404L)
        );

        assertEquals("Academic semester not found.", exception.getMessage());
    }

    @Test
    void listSemesters() {
        Academic_Semester newest = semester(8L, "2026-2027 Fall", true);
        Academic_Semester older = semester(4L, "2025-2026 Spring", false);

        Page<Academic_Semester> page = new PageImpl<>(List.of(newest, older));
        when(academicSemesterRepository.findAll(any(Pageable.class))).thenReturn(page);

        AcademicSemesterListResponse response = academicSemesterService.listSemesters(-1, 0);

        assertEquals(2L, response.getTotal());
        assertEquals(0, response.getPage());
        assertEquals(2, response.getSize());
        assertEquals(2, response.getSemesters().size());

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(academicSemesterRepository).findAll(pageableCaptor.capture());
        Pageable pageable = pageableCaptor.getValue();
        assertEquals(0, pageable.getPageNumber());
        assertEquals(1, pageable.getPageSize());
    }

    @Test
    void getCurrentActiveSemester() {
        Academic_Semester active = semester(77L, "2026-2027 Spring", true);
        when(academicSemesterRepository.findFirstByActiveTrueOrderByStartDateDesc())
            .thenReturn(Optional.of(active));

        AcademicSemesterResponse response = academicSemesterService.getCurrentActiveSemester();

        assertEquals(77L, response.semester_id());
        assertEquals("2026-2027 Spring", response.term_name());
        assertTrue(response.active());
        verify(academicSemesterRepository).findFirstByActiveTrueOrderByStartDateDesc();
    }

    @Test
    void getCurrentActiveSemesterThrowsWhenNoneFound() {
        when(academicSemesterRepository.findFirstByActiveTrueOrderByStartDateDesc())
            .thenReturn(Optional.empty());

        NoSuchElementException exception = assertThrows(
            NoSuchElementException.class,
            () -> academicSemesterService.getCurrentActiveSemester()
        );

        assertEquals("No active semester found.", exception.getMessage());
    }

    @Test
    void activateSemester() {
        Academic_Semester existing = semester(12L, "2026-2027 Fall", false);
        Academic_Semester otherActive = semester(1L, "2025-2026 Spring", true);

        when(academicSemesterRepository.findById(12L)).thenReturn(Optional.of(existing));
        when(academicSemesterRepository.save(any(Academic_Semester.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(academicSemesterRepository.findByActiveOrderByStartDateDesc(true))
            .thenReturn(List.of(semester(12L, "2026-2027 Fall", true), otherActive));

        AcademicSemesterResponse response = academicSemesterService.activateSemester(12L);

        assertTrue(response.active());
        assertEquals(12L, response.semester_id());

        ArgumentCaptor<Academic_Semester> saveCaptor = ArgumentCaptor.forClass(Academic_Semester.class);
        verify(academicSemesterRepository, times(2)).save(saveCaptor.capture());
        assertFalse(saveCaptor.getAllValues().get(1).isActive());
        assertEquals(1L, saveCaptor.getAllValues().get(1).getSemesterId());
    }

    @Test
    void deactivateSemester() {
        Academic_Semester existing = semester(15L, "2026-2027 Spring", true);
        when(academicSemesterRepository.findById(15L)).thenReturn(Optional.of(existing));
        when(academicSemesterRepository.save(any(Academic_Semester.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AcademicSemesterResponse response = academicSemesterService.deactivateSemester(15L);

        assertEquals(15L, response.semester_id());
        assertFalse(response.active());
        verify(academicSemesterRepository, times(1)).save(existing);
    }

    @Test
    void deleteSemester() {
        Academic_Semester existing = semester(20L, "2026-2027 Fall", false);
        when(academicSemesterRepository.findById(20L)).thenReturn(Optional.of(existing));

        academicSemesterService.deleteSemester(20L);

        verify(academicSemesterRepository, times(1)).delete(existing);
    }

    private AcademicSemesterRequest request(String termName, Boolean active) {
        AcademicSemesterRequest request = new AcademicSemesterRequest();
        request.setTerm_name(termName);
        request.setStart_date(LocalDate.of(2026, 9, 1));
        request.setEnd_date(LocalDate.of(2026, 12, 15));
        request.setDeadline(LocalDate.of(2026, 12, 20));
        request.setActive(active);
        return request;
    }

    private Academic_Semester semester(Long id, String termName, boolean active) {
        Academic_Semester semester = new Academic_Semester();
        semester.setSemesterId(id);
        semester.setTermName(termName);
        semester.setStartDate(LocalDate.of(2026, 9, 1));
        semester.setEndDate(LocalDate.of(2026, 12, 15));
        semester.setDeadline(LocalDate.of(2026, 12, 20));
        semester.setActive(active);
        return semester;
    }
}

