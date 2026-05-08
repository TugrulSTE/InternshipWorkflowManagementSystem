package com.internship.management.internshipmanagementbackend.dto;

import java.time.LocalDate;

public record AcademicSemesterResponse(
	Long semester_id,
	String term_name,
	LocalDate start_date,
	LocalDate end_date,
	LocalDate deadline,
	Boolean active
) {
}
