package com.internship.management.internshipmanagementbackend;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.internship.management.internshipmanagementbackend.validation.AcademicSemesterValidator;

class AcademicSemesterValidatorTest {

    private final AcademicSemesterValidator validator = new AcademicSemesterValidator();

    @Test
    void allowsDeadlineAfterSemesterEnd() {
        assertDoesNotThrow(() -> validator.validateDateRange(
            LocalDate.of(2035, 3, 2),
            LocalDate.of(2035, 4, 20),
            LocalDate.of(2035, 4, 22)
        ));
    }

    @Test
    void rejectsDeadlineOnOrBeforeSemesterEnd() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> validator.validateDateRange(
            LocalDate.of(2035, 3, 2),
            LocalDate.of(2035, 4, 20),
            LocalDate.of(2035, 4, 20)
        ));

        assertEquals("deadline must be after end_date.", exception.getMessage());
    }
}
