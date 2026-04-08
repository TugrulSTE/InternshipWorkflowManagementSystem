package com.internship.management.internshipmanagementbackend.validation;

import java.time.LocalDate;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.internship.management.internshipmanagementbackend.dto.AcademicSemesterRequest;

@Component
public class AcademicSemesterValidator {

    public void validateCreateRequest(AcademicSemesterRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("request is required.");
        }
        normalizeRequiredText("term_name", request.getTerm_name());
        LocalDate startDate = requireDate("start_date", request.getStart_date());
        LocalDate endDate = requireDate("end_date", request.getEnd_date());
        LocalDate deadline = requireDate("deadline", request.getDeadline());
        validateDateRange(startDate, endDate, deadline);
    }

    public void validateUpdateRequest(Long semesterId, AcademicSemesterRequest request) {
        if (semesterId == null) {
            throw new IllegalArgumentException("semester_id is required.");
        }
        validateCreateRequest(request);
    }

    public void validateDateRange(LocalDate startDate, LocalDate endDate, LocalDate deadline) {
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("end_date cannot be before start_date.");
        }
        if (deadline.isBefore(startDate)) {
            throw new IllegalArgumentException("deadline cannot be before start_date.");
        }
        if (deadline.isAfter(endDate)) {
            throw new IllegalArgumentException("deadline cannot be after end_date.");
        }
    }

    public String normalizeRequiredText(String fieldName, String value) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        return value.trim();
    }

    public LocalDate requireDate(String fieldName, LocalDate value) {
        if (value == null) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        return value;
    }
}
