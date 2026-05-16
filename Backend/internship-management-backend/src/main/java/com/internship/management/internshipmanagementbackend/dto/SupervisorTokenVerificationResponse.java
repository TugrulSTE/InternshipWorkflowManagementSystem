package com.internship.management.internshipmanagementbackend.dto;

import java.time.Instant;
import java.time.LocalDate;

public record SupervisorTokenVerificationResponse(
	Long application_id,
	String student_name,
	String student_no,
	String student_department,
	String company_name,
	String supervisor_email,
	LocalDate start_date,
	LocalDate end_date,
	String status,
	Instant token_expires_at
) {
}
